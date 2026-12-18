package com.fengplus.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.dto.MailConfigRequest;
import com.fengplus.shop.entity.MailConfig;
import com.fengplus.shop.mapper.MailConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class MailConfigService {

    private static final long CONFIG_ID = 1L;
    private static final Set<String> SECURITY_MODES = Set.of("NONE", "STARTTLS", "SSL");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final MailConfigMapper mapper;
    private final MailSecretCipher cipher;
    private final MailSmtpSender smtpSender;

    public MailConfigService(MailConfigMapper mapper, MailSecretCipher cipher,
                             MailSmtpSender smtpSender) {
        this.mapper = mapper;
        this.cipher = cipher;
        this.smtpSender = smtpSender;
    }

    public MailConfig getEntity() {
        return mapper.selectById(CONFIG_ID);
    }

    public boolean isReady() {
        MailConfig config = getEntity();
        return config != null && Integer.valueOf(1).equals(config.getEnabled())
                && notBlank(config.getHost()) && notBlank(config.getFromAddress())
                && notBlank(config.getRecipientAddress());
    }

    public Map<String, Object> getView() {
        MailConfig config = getEntity();
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("enabled", config != null && Integer.valueOf(1).equals(config.getEnabled()));
        view.put("host", config == null ? "" : config.getHost());
        view.put("port", config == null ? 587 : config.getPort());
        view.put("securityMode", config == null ? "STARTTLS" : config.getSecurityMode());
        view.put("username", config == null ? "" : config.getUsername());
        view.put("passwordConfigured", config != null && notBlank(config.getPasswordEncrypted()));
        view.put("fromAddress", config == null ? "" : config.getFromAddress());
        view.put("fromName", config == null ? "" : config.getFromName());
        view.put("recipientAddress", config == null ? "" : config.getRecipientAddress());
        view.put("updatedAt", config == null || config.getUpdatedAt() == null
                ? "" : config.getUpdatedAt().toString());
        return view;
    }

    @Transactional
    public Map<String, Object> save(MailConfigRequest request) {
        String securityMode = normalize(request.securityMode());
        if (request.host() == null || request.host().isBlank()
                || request.port() == null || request.fromAddress() == null
                || request.fromAddress().isBlank()) {
            throw BusinessException.badRequest("请完整填写 SMTP 地址、端口和发件邮箱");
        }
        if (request.recipientAddress() == null || request.recipientAddress().isBlank()) {
            throw BusinessException.badRequest("请填写接收订单通知的系统邮箱");
        }
        if (!SECURITY_MODES.contains(securityMode)) {
            throw BusinessException.badRequest("不支持的邮件加密方式");
        }
        String fromAddress = request.fromAddress().trim();
        if (!EMAIL.matcher(fromAddress).matches()) {
            throw BusinessException.badRequest("发件邮箱格式不正确");
        }
        String recipientAddress = request.recipientAddress().trim();
        if (!EMAIL.matcher(recipientAddress).matches()) {
            throw BusinessException.badRequest("接收通知邮箱格式不正确");
        }
        MailConfig config = getEntity();
        boolean creating = config == null;
        if (creating) {
            config = new MailConfig();
            config.setId(CONFIG_ID);
        }
        String newPassword = request.password() == null ? "" : request.password().trim();
        if (!newPassword.isEmpty()) {
            config.setPasswordEncrypted(cipher.encrypt(newPassword));
        }
        boolean hasPassword = notBlank(config.getPasswordEncrypted());
        boolean hasUsername = request.username() != null && !request.username().isBlank();
        if (hasUsername && !hasPassword) {
            throw BusinessException.badRequest("填写 SMTP 登录账号时必须同时设置密码或授权码");
        }
        boolean enabled = Boolean.TRUE.equals(request.enabled());
        if (enabled && !hasUsername) {
            throw BusinessException.badRequest("启用邮件服务前请填写 SMTP 登录账号");
        }
        config.setEnabled(enabled ? 1 : 0);
        config.setHost(request.host().trim());
        config.setPort(request.port());
        config.setSecurityMode(securityMode);
        config.setUsername(clean(request.username()));
        config.setFromAddress(fromAddress);
        config.setFromName(clean(request.fromName()));
        config.setRecipientAddress(recipientAddress);
        config.setUpdatedBy(AuthContext.requireUserId());
        config.setUpdatedAt(LocalDateTime.now());
        if (creating) {
            mapper.insert(config);
        } else {
            mapper.updateById(config);
        }
        return getView();
    }

    public void sendTest(String recipient) {
        MailConfig config = getEntity();
        if (config == null) {
            throw BusinessException.conflict("请先保存邮箱配置");
        }
        smtpSender.send(config, recipient.trim(), "FengPlus 邮件发送测试",
                """
                        <div style="font-family:Arial,'Microsoft YaHei',sans-serif;color:#3c2a12;line-height:1.7">
                          <h2 style="color:#b16117">FengPlus 邮件发送测试</h2>
                          <p>这是一封来自 FengPlus 管理后台的测试邮件。</p>
                          <p>如果你收到此邮件，说明当前 SMTP 配置可以正常发送邮件。</p>
                        </div>
                        """);
    }

    private static String normalize(String value) {
        return value == null ? "STARTTLS" : value.trim().toUpperCase();
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
