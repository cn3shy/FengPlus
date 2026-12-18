package com.fengplus.shop.service;

import com.fengplus.common.exception.BusinessException;
import com.fengplus.shop.entity.MailConfig;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Component
public class MailSmtpSender {

    private final MailSecretCipher cipher;

    public MailSmtpSender(MailSecretCipher cipher) {
        this.cipher = cipher;
    }

    public void send(MailConfig config, String recipient, String subject, String html) {
        if (config == null || !Integer.valueOf(1).equals(config.getEnabled())) {
            throw BusinessException.conflict("邮件服务尚未启用");
        }
        String password = cipher.decrypt(config.getPasswordEncrypted());
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(config.getHost());
        sender.setPort(config.getPort() == null ? defaultPort(config.getSecurityMode()) : config.getPort());
        sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        boolean hasUsername = config.getUsername() != null && !config.getUsername().isBlank();
        if (hasUsername) {
            sender.setUsername(config.getUsername());
            sender.setPassword(password);
        }
        Properties properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", String.valueOf(hasUsername));
        properties.put("mail.smtp.starttls.enable",
                String.valueOf("STARTTLS".equals(config.getSecurityMode())));
        properties.put("mail.smtp.ssl.enable",
                String.valueOf("SSL".equals(config.getSecurityMode())));
        properties.put("mail.smtp.connectiontimeout", "10000");
        properties.put("mail.smtp.timeout", "15000");
        properties.put("mail.smtp.writetimeout", "15000");
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            String fromName = config.getFromName() == null ? "" : config.getFromName().trim();
            if (fromName.isEmpty()) {
                helper.setFrom(config.getFromAddress());
            } else {
                helper.setFrom(config.getFromAddress(), fromName);
            }
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(html, true);
            sender.send(message);
        } catch (Exception exception) {
            throw BusinessException.badGateway("邮件发送失败：" + safeError(exception));
        }
    }

    private static int defaultPort(String securityMode) {
        return "SSL".equals(securityMode) ? 465 : 587;
    }

    private static String safeError(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }
        String normalized = message.replaceAll("[\\r\\n]+", " ");
        return normalized.substring(0, Math.min(normalized.length(), 180));
    }
}
