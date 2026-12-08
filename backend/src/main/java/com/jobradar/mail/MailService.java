package com.jobradar.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final boolean enabled;
    private final String from;

    public MailService(ObjectProvider<JavaMailSender> sender,
                       @Value("${app.mail.enabled}") boolean enabled,
                       @Value("${app.mail.from}") String from) {
        this.sender = sender;
        this.enabled = enabled;
        this.from = from;
    }

    public void sendResetLink(String to, String link) {
        if (!enabled) {
            // Zero-config mode: no SMTP needed to try the project locally.
            log.warn("[DEV MAIL] Password reset link for {} -> {}", to, link);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject("Reset your JobRadar password");
            msg.setText("Use this link to choose a new password (valid for 30 minutes):\n\n" + link
                    + "\n\nIf you didn't ask for this, you can ignore this email.");
            sender.getObject().send(msg);
        } catch (Exception e) {
            log.error("Could not send reset email to {}: {}", to, e.getMessage());
        }
    }
}
