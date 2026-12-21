package com.smarterp.notification.service;

import com.smarterp.notification.dto.OrderConfirmedEvent;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationEmailService {
    private final JavaMailSender mailSender;

    @Value("${smarterp.notification.from:notifications@smarterp.local}")
    private String from;

    public void sendOrderConfirmed(OrderConfirmedEvent event) throws AddressException {
        if (event == null || event.eventId() == null || event.eventId().isBlank()
                || !"ORDER_CONFIRMED".equals(event.eventType()) || event.orderId() == null
                || event.orderId() <= 0 || event.totalAmount() == null
                || event.customerEmail() == null || event.customerEmail().isBlank()) {
            throw new IllegalArgumentException("Ã‰vÃ©nement de confirmation invalide");
        }
        InternetAddress recipient = new InternetAddress(event.customerEmail(), true);
        recipient.validate();
        String customerName = event.customerName() == null ? "Client" : event.customerName();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient.getAddress());
        message.setSubject("SmartERP - Confirmation de commande nÂ°" + event.orderId());
        message.setText("Bonjour " + customerName + ",\n\n"
                + "Votre commande nÂ°" + event.orderId() + " a Ã©tÃ© confirmÃ©e.\n"
                + "Montant total : " + event.totalAmount().toPlainString() + "\n\n"
                + "Cordialement,\nÃ‰quipe SmartERP");
        mailSender.send(message);
    }
}
