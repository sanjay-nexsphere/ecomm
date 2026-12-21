package com.smashpoint.payment.service.impl;

import com.smashpoint.config.AppProperties;
import com.smashpoint.order.entities.Order;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.InitResult;
import com.smashpoint.payment.beans.RefundResult;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.PaymentProvider;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MockPaymentProvider implements PaymentProvider {

    private final AppProperties properties;

    @Override
    public PaymentProviderType type() {
        return PaymentProviderType.MOCK;
    }

    @Override
    public InitResult createPayment(Order order, Payment payment, PaymentMethod method) {
        String token = payment.getId() == null ? UUID.randomUUID().toString() : String.valueOf(payment.getId());
        String providerOrderId = "mock_" + token.replace("-", "");
        String checkoutUrl = properties.getFrontendUrl() + "/payment/" + order.getOrderNumber()
                + "?attempt=" + token;
        Instant expiresAt = order.getReservationExpiresAt() != null
                ? order.getReservationExpiresAt()
                : Instant.now().plusSeconds(properties.getPayment().getReservationMinutes() * 60);
        return new InitResult(providerOrderId, checkoutUrl, expiresAt,
                "Mock payment page. Choose success or failure to simulate the gateway response.");
    }

    @Override
    public RefundResult refund(Order order, Payment payment, Refund refund) {
        return new RefundResult("mockrfnd_" + UUID.randomUUID().toString().replace("-", ""),
                true, null);
    }
}
