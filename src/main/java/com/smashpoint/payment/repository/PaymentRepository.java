package com.smashpoint.payment.repository;

import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    Optional<Payment> findFirstByOrderIdOrderByCreatedAtDesc(Long orderId);

    Optional<Payment> findByProviderOrderId(String providerOrderId);

    Optional<Payment> findByProviderPaymentId(String providerPaymentId);

    Optional<Payment> findFirstByProviderEventId(String providerEventId);

    boolean existsByProviderEventId(String providerEventId);

    List<Payment> findTop50ByProviderAndStatusOrderByCreatedAtDesc(PaymentProviderType provider,
                                                                  PaymentAttemptStatus status);

    long countByOrderId(Long orderId);

    List<Payment> findAllByOrderByIdDesc();
}
