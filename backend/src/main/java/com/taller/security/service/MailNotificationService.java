package com.taller.security.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/** Envía notificaciones sin interrumpir una operación de taller si SMTP no está disponible. */
@Service
public class MailNotificationService {
    private static final Logger LOG = LoggerFactory.getLogger(MailNotificationService.class);
    private final JavaMailSender sender;
    private final String from;
    private final String workshopName;

    public MailNotificationService(JavaMailSender sender,
                                   @Value("${app.mail.from:no-reply@taller.local}") String from,
                                   @Value("${app.mail.workshop-name:Taller mecánico}") String workshopName) {
        this.sender = sender;
        this.from = from;
        this.workshopName = workshopName;
    }

    public void send(String to, String subject, String body, List<Attachment> attachments) {
        if (to == null || to.isBlank()) return;
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, !attachments.isEmpty(), "UTF-8");
            helper.setFrom(from); helper.setTo(to); helper.setSubject(subject); helper.setText(body, false);
            for (Attachment attachment : attachments) {
                helper.addAttachment(attachment.name(), new ByteArrayResource(attachment.bytes()), attachment.contentType());
            }
            sender.send(message);
        } catch (Exception exception) {
            LOG.warn("No se pudo enviar correo a {}: {}", to, exception.getMessage());
        }
    }

    public void sendVerificationCode(String to, String code) {
        send(to, workshopName + " · código de acceso", "Tu código de verificación es " + code + ". Vence en 10 minutos y solo puede usarse una vez.", List.of());
    }

    public record Attachment(String name, byte[] bytes, String contentType) { }
}
