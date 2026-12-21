package com.smashpoint.payment.service;

import com.smashpoint.order.entities.Order;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.InitResult;
import com.smashpoint.payment.beans.LinkStatus;
import com.smashpoint.payment.beans.RefundResult;
import com.smashpoint.payment.beans.WebhookEvent;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.service.impl.*;
import java.time.Instant;
import java.util.Map;

/**
 * Abstraction over a payment gateway. The mock provider powers local development and
 * automated tests; Razorpay Payment Links powers real UPI, card, netbanking and wallet
 * payments through a browser-based checkout that also works inside a React Native WebView.
 */
public interface PaymentProvider {

    PaymentProviderType type();

    InitResult createPayment(Order order, Payment payment, PaymentMethod method);

    RefundResult refund(Order order, Payment payment, Refund refund);

    default WebhookEvent parseWebhook(String rawBody, String signature, Map<String, String> headers) {
        return null;
    }

    default LinkStatus fetchLink(String providerOrderId) {
        return null;
    }

}
