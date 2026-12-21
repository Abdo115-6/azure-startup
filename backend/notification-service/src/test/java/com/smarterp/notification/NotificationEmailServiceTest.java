package com.smarterp.notification;

import com.smarterp.notification.dto.OrderConfirmedEvent;
import com.smarterp.notification.service.NotificationEmailService;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationEmailServiceTest {
    @Test
    void sendsConfirmationWithCorrectDestinationAndContent() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        NotificationEmailService service = new NotificationEmailService(mailSender);
        ReflectionTestUtils.setField(service, "from", "notifications@smarterp.local");
        var event = new OrderConfirmedEvent("event-1", "ORDER_CONFIRMED", 42L,
                "contact@atlas.example", "Atlas SARL", new BigDecimal("99.90"), Instant.now());

        service.sendOrderConfirmed(event);

        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertArrayEquals(new String[]{"contact@atlas.example"}, captor.getValue().getTo());
        assertTrue(captor.getValue().getSubject().contains("42"));
        assertTrue(captor.getValue().getText().contains("99.90"));
    }

    @Test
    void rejectsUnknownEventWithoutSendingEmail() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        NotificationEmailService service = new NotificationEmailService(mailSender);
        assertThrows(IllegalArgumentException.class, () -> service.sendOrderConfirmed(
                new OrderConfirmedEvent("event-2", "INVALID", 1L,
                        "contact@atlas.example", "Atlas SARL", BigDecimal.TEN, Instant.now())));
        verifyNoInteractions(mailSender);
    }
}
