package com.fengplus.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.entity.ExchangeOrder;
import com.fengplus.shop.entity.Goods;
import com.fengplus.shop.entity.MailConfig;
import com.fengplus.shop.entity.MailDelivery;
import com.fengplus.shop.mapper.MailDeliveryMapper;
import com.fengplus.system.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class MailDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(MailDeliveryService.class);
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final MailDeliveryMapper mapper;
    private final MailConfigService configService;
    private final MailSmtpSender smtpSender;

    public MailDeliveryService(MailDeliveryMapper mapper, MailConfigService configService,
                               MailSmtpSender smtpSender) {
        this.mapper = mapper;
        this.configService = configService;
        this.smtpSender = smtpSender;
    }

    /**
     * 在订单创建事务内写入待发送通知。邮件模块异常不能阻止用户下单。
     */
    @Transactional
    public void notifyOrderCreated(ExchangeOrder order, Goods goods, User user) {
        try {
            MailConfig config = configService.getEntity();
            if (!ready(config)) {
                return;
            }
            String key = "order:" + order.getId() + ":created";
            MailDelivery existing = mapper.selectOne(new QueryWrapper<MailDelivery>()
                    .eq("idempotency_key", key));
            if (existing != null) {
                return;
            }
            enqueue(key, order, goods, user, config.getRecipientAddress(),
                    "ORDER_CREATED", null);
        } catch (Exception exception) {
            log.error("Failed to enqueue new-order notification, orderId={}", order.getId(), exception);
        }
    }

    @Transactional
    public MailDelivery enqueueResend(ExchangeOrder order, Goods goods, User user,
                                      Long operatorId) {
        MailConfig config = configService.getEntity();
        if (!ready(config)) {
            throw BusinessException.conflict("邮件服务尚未配置或未启用，请先前往设置完成配置");
        }
        return enqueue("order:" + order.getId() + ":resend:" + UUID.randomUUID(),
                order, goods, user, config.getRecipientAddress(), "ORDER_RESEND", operatorId);
    }

    private MailDelivery enqueue(String key, ExchangeOrder order, Goods goods, User user,
                                 String recipient, String kind, Long operatorId) {
        String goodsName = goods == null || goods.getName() == null ? "兑换商品" : goods.getName();
        String username = user == null ? "" : clean(user.getUsername());
        String nickname = user == null ? "" : clean(user.getNickname());
        String displayName = !nickname.isEmpty() ? nickname
                : !username.isEmpty() ? username : "用户 #" + order.getUserId();
        String subject = "新订单｜" + headerSafe(displayName) + " 下单了「" + headerSafe(goodsName) + "」";
        String html = buildOrderHtml(order, goodsName, displayName, username);
        LocalDateTime now = LocalDateTime.now();
        MailDelivery delivery = new MailDelivery();
        delivery.setIdempotencyKey(key);
        delivery.setOrderId(order.getId());
        delivery.setKind(kind);
        delivery.setRecipient(recipient.trim());
        delivery.setSubject(subject);
        delivery.setContentText(html);
        delivery.setStatus("PENDING");
        delivery.setAttemptCount(0);
        delivery.setCreatedBy(operatorId);
        delivery.setCreatedAt(now);
        delivery.setUpdatedAt(now);
        mapper.insert(delivery);
        return delivery;
    }

    private static String buildOrderHtml(ExchangeOrder order, String goodsName,
                                         String displayName, String username) {
        String source = "GACHA".equals(order.getSource()) ? "小蜜蜂祈愿" : "商品兑换";
        String createdAt = order.getCreatedAt() == null ? DISPLAY_TIME.format(LocalDateTime.now())
                : DISPLAY_TIME.format(order.getCreatedAt());
        String usernameLine = username.isEmpty() ? ""
                : "<div style=\"margin-top:4px;color:#8b7b6a;font-size:13px\">@"
                + escape(username) + "</div>";
        String remarkRow = clean(order.getRemark()).isEmpty() ? ""
                : detailRow("订单备注", escape(order.getRemark()));
        String originalCost = order.getOriginalPointsCost() != null
                && order.getPointsCost() != null
                && !order.getOriginalPointsCost().equals(order.getPointsCost())
                ? "<span style=\"margin-left:10px;color:#a99b8b;text-decoration:line-through\">原价 "
                + order.getOriginalPointsCost() + "</span>"
                : "";
        return """
                <!doctype html>
                <html lang="zh-CN">
                <body style="margin:0;padding:0;background:#f7f3ec;font-family:Arial,'Microsoft YaHei',sans-serif;color:#3c2a12">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f7f3ec;padding:28px 12px">
                    <tr><td align="center">
                      <table role="presentation" width="620" cellspacing="0" cellpadding="0" style="width:100%%;max-width:620px;background:#ffffff;border:1px solid #eadfd0;border-radius:18px;overflow:hidden">
                        <tr><td style="padding:26px 30px;background:#2b2118">
                          <div style="color:#f3b85f;font-size:12px;letter-spacing:2px">FENGPLUS 新订单通知</div>
                          <div style="margin-top:10px;color:#ffffff;font-size:23px;font-weight:700">有一笔新订单等待处理</div>
                        </td></tr>
                        <tr><td style="padding:28px 30px 10px">
                          <div style="padding:18px 20px;background:#fff7e9;border-radius:14px">
                            <div style="font-size:17px;font-weight:700;line-height:1.6">
                              <span style="color:#b16117">%s</span>
                              <span>下单了「%s」</span>
                            </div>
                            %s
                          </div>
                        </td></tr>
                        <tr><td style="padding:12px 30px 4px">
                          <table role="presentation" width="100%%" cellspacing="0" cellpadding="0">
                            %s
                            %s
                            <tr><td style="padding:12px 0;border-top:1px solid #eee5da;color:#8b7b6a;font-size:13px">订单来源</td><td align="right" style="padding:12px 0;border-top:1px solid #eee5da;font-size:14px;font-weight:600">%s</td></tr>
                            <tr><td style="padding:12px 0;border-top:1px solid #eee5da;color:#8b7b6a;font-size:13px">消耗小蜜蜂</td><td align="right" style="padding:12px 0;border-top:1px solid #eee5da;font-size:14px;font-weight:700;color:#b16117">%s 只%s</td></tr>
                            %s
                            <tr><td style="padding:12px 0;border-top:1px solid #eee5da;color:#8b7b6a;font-size:13px">下单时间</td><td align="right" style="padding:12px 0;border-top:1px solid #eee5da;font-size:14px">%s</td></tr>
                          </table>
                        </td></tr>
                        <tr><td style="padding:20px 30px 28px">
                          <div style="padding-top:16px;border-top:1px solid #eee5da;color:#8b7b6a;font-size:12px;line-height:1.7">
                            这是一封由 FengPlus 自动发送的系统通知，请前往管理后台处理订单。
                          </div>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(
                escape(displayName),
                escape(goodsName),
                usernameLine,
                detailRow("订单号", escape(order.getOrderNo())),
                detailRow("下单用户", escape(displayName) + (username.isEmpty() ? ""
                        : " <span style=\"color:#8b7b6a\">@" + escape(username) + "</span>")),
                source,
                order.getPointsCost() == null ? 0 : order.getPointsCost(),
                originalCost,
                remarkRow,
                createdAt
        );
    }

    private static String detailRow(String label, String value) {
        return "<tr><td style=\"padding:12px 0;border-top:1px solid #eee5da;color:#8b7b6a;font-size:13px\">"
                + escape(label)
                + "</td><td align=\"right\" style=\"padding:12px 0;border-top:1px solid #eee5da;font-size:14px;font-weight:600\">"
                + value
                + "</td></tr>";
    }

    public Map<Long, Map<String, Object>> latestByOrders(List<Long> orderIds) {
        Map<Long, Map<String, Object>> result = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return result;
        }
        List<MailDelivery> rows = mapper.selectList(new QueryWrapper<MailDelivery>()
                .in("order_id", orderIds)
                .orderByDesc("id"));
        Map<Long, MailDelivery> latest = new LinkedHashMap<>();
        for (MailDelivery row : rows) {
            latest.putIfAbsent(row.getOrderId(), row);
        }
        for (MailDelivery row : latest.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("mailId", row.getId());
            item.put("mailKind", row.getKind());
            item.put("mailStatus", row.getStatus());
            item.put("mailError", row.getLastError());
            item.put("mailSentAt", row.getSentAt() == null ? "" : row.getSentAt().toString());
            item.put("mailSubject", row.getSubject());
            item.put("mailRecipient", row.getRecipient());
            result.put(row.getOrderId(), item);
        }
        return result;
    }

    @Scheduled(fixedDelayString = "${fp.mail.poll-interval:5000}",
            initialDelayString = "${fp.mail.initial-delay:10000}")
    public void processPending() {
        if (!configService.isReady()) {
            return;
        }
        LocalDateTime staleBefore = LocalDateTime.now().minusMinutes(10);
        mapper.update(null, new UpdateWrapper<MailDelivery>()
                .eq("status", "SENDING")
                .lt("updated_at", staleBefore)
                .set("status", "FAILED")
                .set("last_error", "发送超时，结果未知；请确认收件情况后手动重发")
                .set("updated_at", LocalDateTime.now()));
        List<MailDelivery> pending = mapper.selectList(new QueryWrapper<MailDelivery>()
                .eq("status", "PENDING")
                .orderByAsc("id")
                .last("LIMIT 10"));
        for (MailDelivery delivery : pending) {
            processOne(delivery);
        }
    }

    private void processOne(MailDelivery delivery) {
        LocalDateTime now = LocalDateTime.now();
        int claimed = mapper.update(null, new UpdateWrapper<MailDelivery>()
                .eq("id", delivery.getId())
                .eq("status", "PENDING")
                .set("status", "SENDING")
                .setSql("attempt_count = attempt_count + 1")
                .set("updated_at", now));
        if (claimed == 0) {
            return;
        }
        try {
            MailConfig config = configService.getEntity();
            smtpSender.send(config, delivery.getRecipient(), delivery.getSubject(),
                    delivery.getContentText());
            MailDelivery sent = new MailDelivery();
            sent.setId(delivery.getId());
            sent.setStatus("SENT");
            sent.setSentAt(LocalDateTime.now());
            sent.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(sent);
        } catch (Exception exception) {
            log.warn("Order notification delivery failed, id={}", delivery.getId(), exception);
            MailDelivery failed = new MailDelivery();
            failed.setId(delivery.getId());
            failed.setStatus("FAILED");
            failed.setLastError(safeError(exception));
            failed.setUpdatedAt(LocalDateTime.now());
            mapper.updateById(failed);
        }
    }

    private static boolean ready(MailConfig config) {
        return config != null && Integer.valueOf(1).equals(config.getEnabled())
                && clean(config.getRecipientAddress()).length() > 0
                && clean(config.getHost()).length() > 0
                && clean(config.getFromAddress()).length() > 0;
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }

    private static String headerSafe(String value) {
        return value == null ? "" : value.replaceAll("[\\r\\n]+", " ").trim();
    }

    private static String safeError(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }
        String normalized = message.replaceAll("[\\r\\n]+", " ");
        return normalized.substring(0, Math.min(normalized.length(), 300));
    }
}
