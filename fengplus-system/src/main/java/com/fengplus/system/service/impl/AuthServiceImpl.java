package com.fengplus.system.service.impl;

import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.config.FengPlusProperties;
import com.fengplus.system.config.ShyIdProperties;
import com.fengplus.system.service.AuthService;
import com.fengplus.system.service.UserService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.RemoteJWKSet;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final String STATE_PREFIX = "fp:oidc:state:";
    private static final String SESSION_PREFIX = "fp:session:";
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final Duration SESSION_TTL = Duration.ofDays(7);
    private static final long DISCOVERY_TTL_MILLIS = 10 * 60 * 1000L;

    private final StringRedisTemplate redisTemplate;
    private final ShyIdProperties shyIdProperties;
    private final FengPlusProperties fpProperties;
    private final UserService userService;
    private final RestClient restClient = RestClient.create();
    private final SecureRandom secureRandom = new SecureRandom();

    private volatile JsonNode discovery;
    private volatile long discoveryAt;

    public AuthServiceImpl(StringRedisTemplate redisTemplate, ShyIdProperties shyIdProperties,
                           FengPlusProperties fpProperties, UserService userService) {
        this.redisTemplate = redisTemplate;
        this.shyIdProperties = shyIdProperties;
        this.fpProperties = fpProperties;
        this.userService = userService;
    }

    @Override
    public String beginLogin(String redirectPath) {
        String state = randomToken(24);
        String codeVerifier = randomToken(48);
        String nonce = randomToken(24);
        String safeRedirect = sanitizeRedirect(redirectPath);
        String codeChallenge = base64Url(sha256(codeVerifier.getBytes(StandardCharsets.US_ASCII)));
        redisTemplate.opsForValue().set(STATE_PREFIX + state,
                codeVerifier + "|" + nonce + "|" + safeRedirect, STATE_TTL);

        JsonNode discoveryNode = discovery();
        String authorizationEndpoint = discoveryNode.path("authorization_endpoint").asText();
        if (authorizationEndpoint.isBlank()) {
            authorizationEndpoint = shyIdProperties.issuerBase() + "/oauth2/authorize";
        }
        return UriComponentsBuilder.fromUriString(authorizationEndpoint)
                .queryParam("response_type", "code")
                .queryParam("client_id", shyIdProperties.clientId())
                .queryParam("redirect_uri", fpProperties.callbackUrl())
                .queryParam("scope", "openid profile:nickname profile:avatar email app_roles")
                .queryParam("state", state)
                .queryParam("nonce", nonce)
                .queryParam("code_challenge", codeChallenge)
                .queryParam("code_challenge_method", "S256")
                .build()
                .encode()
                .toUriString();
    }

    @Override
    public Map<String, Object> completeLogin(String code, String state) {
        if (code == null || code.isBlank() || state == null || state.isBlank()) {
            throw BusinessException.badRequest("登录参数不完整");
        }
        String stateKey = STATE_PREFIX + state;
        String stored = redisTemplate.opsForValue().get(stateKey);
        if (stored == null) {
            throw BusinessException.unauthorized("登录已过期，请重新登录");
        }
        redisTemplate.delete(stateKey);
        String[] parts = stored.split("\\|", 3);
        if (parts.length < 2) {
            throw BusinessException.unauthorized("登录状态无效，请重新登录");
        }
        String codeVerifier = parts[0];
        String nonce = parts[1];
        String redirectPath = parts.length >= 3 ? sanitizeRedirect(parts[2]) : "";

        JsonNode discoveryNode = discovery();
        String tokenEndpoint = discoveryNode.path("token_endpoint").asText();
        String jwksUri = discoveryNode.path("jwks_uri").asText();
        if (tokenEndpoint.isBlank() || jwksUri.isBlank()) {
            throw BusinessException.badGateway("登录服务配置不完整");
        }

        JsonNode tokenResponse;
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("code", code);
            form.add("redirect_uri", fpProperties.callbackUrl());
            form.add("code_verifier", codeVerifier);
            String basic = Base64.getEncoder().encodeToString(
                    (shyIdProperties.clientId() + ":" + shyIdProperties.clientSecret())
                            .getBytes(StandardCharsets.UTF_8));
            tokenResponse = restClient.post()
                    .uri(tokenEndpoint)
                    .header(HttpHeaders.AUTHORIZATION, "Basic " + basic)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            log.warn("ShyID token exchange failed status={}", exception.getStatusCode().value());
            throw BusinessException.unauthorized("登录失败，请重新登录");
        } catch (Exception exception) {
            log.warn("ShyID token exchange failed", exception);
            throw BusinessException.badGateway("登录服务暂时不可用，请稍后再试");
        }
        if (tokenResponse == null || !tokenResponse.hasNonNull("id_token")) {
            throw BusinessException.badGateway("登录服务返回数据不完整");
        }
        String idToken = tokenResponse.get("id_token").asText();
        JWTClaimsSet claims = verifyIdToken(idToken, jwksUri, nonce);
        JsonNode userInfo = fetchUserInfo(discoveryNode, tokenResponse);

        String sub = claimString(claims, "sub");
        if (sub == null || sub.isBlank()) {
            sub = jsonString(userInfo, "sub");
        }
        if (sub == null || sub.isBlank()) {
            throw BusinessException.unauthorized("登录服务未返回用户标识");
        }
        String preferredUsername = firstNonBlank(
                claimString(claims, "preferred_username"),
                jsonString(userInfo, "preferred_username"),
                jsonString(userInfo, "username"));
        String name = firstNonBlank(
                claimString(claims, "name"),
                jsonString(userInfo, "name"),
                jsonString(userInfo, "nickname"));
        String picture = firstNonBlank(
                claimString(claims, "picture"),
                jsonString(userInfo, "picture"),
                jsonString(userInfo, "avatarUrl"),
                jsonString(userInfo, "avatar"));
        String email = firstNonBlank(
                claimString(claims, "email"),
                jsonString(userInfo, "email"));
        String username = firstNonBlank(preferredUsername, name, sub);
        String nickname = firstNonBlank(name, preferredUsername, "用户");
        Map<String, Object> user = new LinkedHashMap<>(
                userService.loginOrCreateUser(sub, username, nickname, picture, email,
                        appRoles(claims, userInfo)));
        user.put("redirect", redirectPath);
        return user;
    }

    private static String appRoles(JWTClaimsSet claims, JsonNode userInfo) {
        java.util.LinkedHashSet<String> roles = new java.util.LinkedHashSet<>();
        Object role = claims.getClaim("role");
        if (role != null && !String.valueOf(role).isBlank()) {
            roles.add(String.valueOf(role).trim().toUpperCase());
        }
        Object claim = claims.getClaim("app_roles");
        if (claim instanceof java.util.List<?> values) {
            for (Object value : values) {
                if (value != null && !String.valueOf(value).isBlank()) {
                    roles.add(String.valueOf(value).trim().toUpperCase());
                }
            }
        }
        String textRole = userInfo.path("role").asText("");
        if (!textRole.isBlank()) {
            roles.add(textRole.trim().toUpperCase());
        }
        JsonNode node = userInfo.path("app_roles");
        if (node.isArray()) {
            node.forEach(item -> {
                String value = item.asText("").trim().toUpperCase();
                if (!value.isBlank()) roles.add(value);
            });
        }
        return roles.isEmpty() ? "USER" : String.join(",", roles);
    }
    private static String sanitizeRedirect(String redirectPath) {
        if (redirectPath == null || redirectPath.isBlank()) {
            return "";
        }
        String value = redirectPath.trim();
        if (value.length() > 200 || value.startsWith("//")
                || !value.matches("^/[A-Za-z0-9/_.\\-?=&%]*$")) {
            return "";
        }
        return value;
    }

    private JWTClaimsSet verifyIdToken(String idToken, String jwksUri, String expectedNonce) {
        try {
            SignedJWT signedJWT = SignedJWT.parse(idToken);
            JWKSource<SecurityContext> jwkSource = new RemoteJWKSet<>(new URL(jwksUri));
            DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
            processor.setJWSKeySelector(new JWSVerificationKeySelector<>(
                    JWSAlgorithm.RS256, jwkSource));
            JWTClaimsSet claims = processor.process(signedJWT, null);

            String issuer = shyIdProperties.issuerBase();
            if (claims.getIssuer() == null || !issuer.equals(claims.getIssuer().replaceAll("/+$", ""))) {
                throw new IllegalStateException("issuer mismatch");
            }
            String nonce = claimString(claims, "nonce");
            if (nonce == null || expectedNonce == null || !expectedNonce.equals(nonce)) {
                throw new IllegalStateException("nonce mismatch");
            }
            if (claims.getExpirationTime() != null
                    && claims.getExpirationTime().toInstant().isBefore(Instant.now().minusSeconds(60))) {
                throw new IllegalStateException("id_token expired");
            }
            return claims;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            log.warn("ShyID id_token verification failed: {}", exception.getMessage());
            throw BusinessException.unauthorized("登录凭证校验失败，请重新登录");
        }
    }

    @Override
    public String createSession(Long userId) {
        String token = randomToken(32);
        redisTemplate.opsForValue().set(SESSION_PREFIX + token, String.valueOf(userId), SESSION_TTL);
        return signToken(token);
    }

    @Override
    public Long resolveUserId(String cookieValue) {
        String token = verifySignedToken(cookieValue);
        if (token == null) {
            return null;
        }
        String value = redisTemplate.opsForValue().get(SESSION_PREFIX + token);
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    @Override
    public void logout(String cookieValue) {
        String token = verifySignedToken(cookieValue);
        if (token != null) {
            redisTemplate.delete(SESSION_PREFIX + token);
        }
    }

    @Override
    public void clearUserSessions(Long userId) {
        String pattern = SESSION_PREFIX + "*";
        var keys = redisTemplate.scan(ScanOptions.scanOptions().match(pattern).count(500).build());
        while (keys.hasNext()) {
            String key = keys.next();
            String value = redisTemplate.opsForValue().get(key);
            if (userId != null && value != null && value.equals(String.valueOf(userId))) {
                redisTemplate.delete(key);
            }
        }
    }

    private String signToken(String token) {
        return token + "." + base64Url(hmac(token));
    }

    private String verifySignedToken(String cookieValue) {
        if (cookieValue == null || cookieValue.isBlank()) {
            return null;
        }
        int dot = cookieValue.lastIndexOf('.');
        if (dot <= 0 || dot == cookieValue.length() - 1) {
            return null;
        }
        String token = cookieValue.substring(0, dot);
        String signature = cookieValue.substring(dot + 1);
        String expected = base64Url(hmac(token));
        if (!MessageDigest.isEqual(signature.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        return token;
    }

    private byte[] hmac(String token) {
        try {
            String secret = fpProperties.sessionSecret();
            if (secret == null || secret.isBlank()) {
                secret = "fengplus-dev-session-secret";
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(token.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException("会话签名失败", exception);
        }
    }

    private JsonNode discovery() {
        long now = System.currentTimeMillis();
        JsonNode cached = discovery;
        if (cached != null && now - discoveryAt < DISCOVERY_TTL_MILLIS) {
            return cached;
        }
        synchronized (this) {
            if (discovery != null && System.currentTimeMillis() - discoveryAt < DISCOVERY_TTL_MILLIS) {
                return discovery;
            }
            String url = shyIdProperties.issuerBase() + "/.well-known/openid-configuration";
            try {
                JsonNode node = restClient.get().uri(url).retrieve().body(JsonNode.class);
                if (node == null || node.path("token_endpoint").asText().isBlank()) {
                    throw new IllegalStateException("OIDC discovery missing endpoints");
                }
                discovery = node;
                discoveryAt = System.currentTimeMillis();
                return node;
            } catch (Exception exception) {
                log.warn("ShyID discovery failed url={} error={}", url, exception.getMessage());
                throw BusinessException.badGateway("登录服务暂时不可用，请稍后再试");
            }
        }
    }

    private String randomToken(int byteLength) {
        byte[] bytes = new byte[byteLength];
        secureRandom.nextBytes(bytes);
        return base64Url(bytes);
    }

    private static byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private JsonNode fetchUserInfo(JsonNode discoveryNode, JsonNode tokenResponse) {
        String userInfoEndpoint = discoveryNode.path("userinfo_endpoint").asText();
        String accessToken = tokenResponse.hasNonNull("access_token")
                ? tokenResponse.get("access_token").asText() : "";
        if (userInfoEndpoint.isBlank() || accessToken.isBlank()) {
            throw BusinessException.badGateway("登录服务配置不完整：缺少 userinfo 端点");
        }
        try {
            JsonNode userInfo = restClient.get()
                    .uri(userInfoEndpoint)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
            if (userInfo == null || jsonString(userInfo, "sub") == null) {
                throw BusinessException.badGateway("ShyID 用户资料返回异常");
            }
            return userInfo;
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            log.warn("ShyID userinfo fetch failed: {}", exception.getMessage());
            throw BusinessException.badGateway("获取 ShyID 用户资料失败，请稍后再试");
        }
    }

    private static String jsonString(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) {
            return null;
        }
        String value = node.get(field).asText();
        return value == null || value.isBlank() ? null : value;
    }

    private static String claimString(JWTClaimsSet claims, String name) {
        try {
            Object value = claims.getClaim(name);
            return value == null ? null : String.valueOf(value);
        } catch (Exception exception) {
            return null;
        }
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
