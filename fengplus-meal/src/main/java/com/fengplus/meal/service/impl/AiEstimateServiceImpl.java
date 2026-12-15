package com.fengplus.meal.service.impl;

import com.fengplus.common.exception.BusinessException;
import com.fengplus.meal.config.DeepSeekProperties;
import com.fengplus.meal.entity.AiUsage;
import com.fengplus.meal.mapper.AiUsageMapper;
import com.fengplus.meal.service.AiEstimateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiEstimateServiceImpl implements AiEstimateService {

    private static final Logger log = LoggerFactory.getLogger(AiEstimateServiceImpl.class);

    private static final String SYSTEM_PROMPT = """
            你是一个专业的营养与餐饮价格估算助手。请根据用户提供的餐食图片估算菜品、热量和金额。
            只输出一个 JSON 对象，不要输出 Markdown 代码块或任何额外说明。
            JSON 格式固定为：
            {"items":[{"name":"菜品名称","portion":"分量描述","calorie":热量整数千卡,"price":价格数字元}],"totalCalorie":总热量整数,"totalCost":总金额数字}
            要求：name 使用中文菜品名；portion 描述分量，例如“1份”“1碗”；calorie 为整数；price 单位为人民币元，保留两位小数；
            如果图片中有多道菜，请分别列出；无法确认时给出合理估算。
            """;

    private static final String USER_PROMPT = "请识别这张餐食图片，估算每道菜的菜品名称、分量、热量（千卡）和价格（元）。";

    private final DeepSeekProperties properties;
    private final AiUsageMapper usageMapper;
    private final ObjectMapper objectMapper;
    private final RestClient restClient = RestClient.create();

    public AiEstimateServiceImpl(DeepSeekProperties properties, AiUsageMapper usageMapper,
                                 ObjectMapper objectMapper) {
        this.properties = properties;
        this.usageMapper = usageMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> estimate(Long userId, List<Map<String, Object>> fileDataList) {
        String model = properties.modelOrDefault();
        String apiKey = properties.apiKey();
        if (apiKey == null || apiKey.isBlank()) {
            recordUsage(userId, model, 0, 0, 0, false, "AI 服务未配置");
            throw BusinessException.badGateway("AI 服务未配置，请手动填写");
        }
        if (fileDataList == null || fileDataList.isEmpty()) {
            throw BusinessException.badRequest("图片内容为空");
        }

        int promptTokens = 0;
        int completionTokens = 0;
        int totalTokens = 0;
        boolean usageRecorded = false;
        try {
            List<Map<String, Object>> content = new ArrayList<>();
            content.add(Map.of("type", "text", "text", USER_PROMPT));
            for (Map<String, Object> fileData : fileDataList) {
                byte[] data = (byte[]) fileData.get("data");
                if (data == null || data.length == 0) {
                    throw BusinessException.badRequest("图片内容为空");
                }
                String contentType = String.valueOf(fileData.get("contentType"));
                String dataUrl = "data:" + contentType + ";base64,"
                        + Base64.getEncoder().encodeToString(data);
                Map<String, Object> imageUrl = new LinkedHashMap<>();
                imageUrl.put("url", dataUrl);
                Map<String, Object> imagePart = new LinkedHashMap<>();
                imagePart.put("type", "image_url");
                imagePart.put("image_url", imageUrl);
                content.add(imagePart);
            }

            List<Map<String, Object>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
            messages.add(Map.of("role", "user", "content", content));

            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.2);

            JsonNode response = restClient.post()
                    .uri(properties.normalizedBaseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw new IllegalStateException("empty AI response");
            }
            JsonNode usage = response.path("usage");
            promptTokens = usage.path("prompt_tokens").asInt(0);
            completionTokens = usage.path("completion_tokens").asInt(0);
            totalTokens = usage.path("total_tokens").asInt(promptTokens + completionTokens);

            JsonNode choices = response.path("choices");
            JsonNode first = choices.isArray() && choices.size() > 0 ? choices.get(0) : null;
            if (first == null) {
                throw new IllegalStateException("AI response has no choices");
            }
            String text = first.path("message").path("content").asText("");
            String promptText = "用户上传了 " + fileDataList.size() + " 张餐食图片。";
            log.debug("AI estimate images={} {}", fileDataList.size(), promptText);
            Map<String, Object> parsed = parseEstimate(text);

            recordUsage(userId, model, promptTokens, completionTokens, totalTokens, true, null);
            usageRecorded = true;
            return parsed;
        } catch (BusinessException exception) {
            if (!usageRecorded) {
                recordUsage(userId, model, promptTokens, completionTokens, totalTokens, false,
                        truncate(exception.getMessage(), 500));
            }
            log.warn("AI estimate rejected userId={} error={}", userId, exception.getMessage());
            throw exception;
        } catch (Exception exception) {
            if (!usageRecorded) {
                recordUsage(userId, model, promptTokens, completionTokens, totalTokens, false,
                        truncate(exception.getMessage(), 500));
            }
            log.warn("AI estimate failed userId={} error={}", userId, exception.getMessage());
            throw BusinessException.badGateway("AI 估算失败，请重试或手动填写");
        }
    }

    private Map<String, Object> parseEstimate(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalStateException("empty AI content");
        }
        int firstBrace = text.indexOf('{');
        int lastBrace = text.lastIndexOf('}');
        if (firstBrace < 0 || lastBrace <= firstBrace) {
            throw new IllegalStateException("AI content is not JSON");
        }
        String json = text.substring(firstBrace, lastBrace + 1);
        JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (Exception exception) {
            throw new IllegalStateException("AI content JSON parse failed", exception);
        }
        JsonNode itemsNode = root.path("items");
        if (!itemsNode.isArray() || itemsNode.size() == 0) {
            throw new IllegalStateException("AI content has no items");
        }
        List<Map<String, Object>> items = new ArrayList<>();
        int totalCalorie = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        for (int i = 0; i < itemsNode.size() && items.size() < 50; i++) {
            JsonNode node = itemsNode.get(i);
            String name = node.path("name").asText("").trim();
            if (name.isEmpty()) {
                continue;
            }
            if (name.length() > 64) {
                name = name.substring(0, 64);
            }
            String portion = node.path("portion").asText("").trim();
            if (portion.isEmpty()) {
                portion = "1份";
            }
            if (portion.length() > 64) {
                portion = portion.substring(0, 64);
            }
            int calorie = Math.max(0, parseInteger(node.path("calorie")));
            BigDecimal price = parseMoney(node.path("price"));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name);
            item.put("portion", portion);
            item.put("calorie", calorie);
            item.put("price", price);
            items.add(item);
            totalCalorie += calorie;
            totalCost = totalCost.add(price);
        }
        if (items.isEmpty()) {
            throw new IllegalStateException("AI content has no valid items");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("totalCalorie", totalCalorie);
        result.put("totalCost", totalCost.setScale(2, RoundingMode.HALF_UP));
        return result;
    }

    private void recordUsage(Long userId, String model, int promptTokens, int completionTokens,
                             int totalTokens, boolean success, String errorMessage) {
        try {
            AiUsage usage = new AiUsage();
            usage.setUserId(userId);
            usage.setModel(model);
            usage.setPromptTokens(promptTokens);
            usage.setCompletionTokens(completionTokens);
            usage.setTotalTokens(totalTokens);
            usage.setSuccess(success ? 1 : 0);
            usage.setErrorMessage(errorMessage);
            usage.setCreatedAt(LocalDateTime.now());
            usageMapper.insert(usage);
        } catch (Exception exception) {
            log.warn("Failed to record AI usage: {}", exception.getMessage());
        }
    }

    @Override
    public Map<String, Object> adminUsage(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        Map<String, Object> summaryRow = usageMapper.selectSummary();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalCalls", toLong(summaryRow.get("totalCalls")));
        summary.put("successCount", toLong(summaryRow.get("successCount")));
        summary.put("failCount", toLong(summaryRow.get("failCount")));
        summary.put("totalPromptTokens", toLong(summaryRow.get("totalPromptTokens")));
        summary.put("totalCompletionTokens", toLong(summaryRow.get("totalCompletionTokens")));
        summary.put("totalTokens", toLong(summaryRow.get("totalTokens")));
        summary.put("todayCalls", toLong(summaryRow.get("todayCalls")));

        List<Map<String, Object>> recent = new ArrayList<>();
        for (Map<String, Object> row : usageMapper.selectRecent(safeLimit)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", toLong(row.get("id")));
            item.put("userId", toLong(row.get("userId")));
            item.put("username", row.get("username"));
            item.put("nickname", row.get("nickname"));
            item.put("model", row.get("model"));
            item.put("promptTokens", toInt(row.get("promptTokens")));
            item.put("completionTokens", toInt(row.get("completionTokens")));
            item.put("totalTokens", toInt(row.get("totalTokens")));
            item.put("success", toInt(row.get("success")) == 1);
            item.put("errorMessage", row.get("errorMessage"));
            item.put("createdAt", row.get("createdAt"));
            recent.add(item);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("recent", recent);
        return result;
    }

    private static int parseInteger(JsonNode node) {
        if (node.isNumber()) {
            return (int) Math.round(node.asDouble());
        }
        try {
            return (int) Math.round(Double.parseDouble(node.asText("0").replaceAll("[^0-9.\\-]", "")));
        } catch (Exception exception) {
            return 0;
        }
    }

    private static BigDecimal parseMoney(JsonNode node) {
        try {
            double value;
            if (node.isNumber()) {
                value = node.asDouble();
            } else {
                String text = node.asText("0").replaceAll("[^0-9.\\-]", "");
                value = Double.parseDouble(text);
            }
            if (Double.isNaN(value) || Double.isInfinite(value) || value < 0) {
                value = 0;
            }
            return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception exception) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static int toInt(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
