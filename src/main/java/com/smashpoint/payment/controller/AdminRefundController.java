package com.smashpoint.payment.controller;

import com.smashpoint.common.ApiException;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.RefundRequest;
import com.smashpoint.payment.beans.RefundSummaryView;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.entities.RefundStatus;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.repository.RefundRepository;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE')")
public class AdminRefundController {

    private final PaymentService paymentService;
    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;
    private final CurrentUserService currentUserService;

    @GetMapping("/refunds")
    public ResponseEntity<List<RefundSummaryView>> refunds(
            @RequestParam(required = false) RefundStatus status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(refundRepository.search(status, from, to).stream().map(this::view).toList());
    }

    @PostMapping("/orders/{orderNumber}/refund")
    public ResponseEntity<RefundSummaryView> refund(@PathVariable String orderNumber,
                                                @Valid @RequestBody RefundRequest request) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> com.smashpoint.common.ApiException.notFound("Order not found."));
        Refund refund = paymentService.refundOrder(order, request.amount(), request.reason(),
                currentUserService.current().name(), "ADMIN-REFUND-" + orderNumber + "-"
                        + System.nanoTime());
        return ResponseEntity.ok(view(refund));
    }

    @PostMapping("/refunds/{id}/retry")
    public ResponseEntity<RefundSummaryView> retry(@PathVariable Long id) {
        return ResponseEntity.ok(view(paymentService.retryRefund(id)));
    }

    @PostMapping("/refunds/{id}/complete")
    public ResponseEntity<RefundSummaryView> complete(@PathVariable Long id,
                                                  @RequestBody(required = false) Map<String, String> body) {
        String note = body == null ? "Manual refund marked complete by finance." : body.get("note");
        return ResponseEntity.ok(view(paymentService.markRefundProcessed(id, note)));
    }

    private RefundSummaryView view(Refund refund) {
        return new RefundSummaryView(refund.getId(), refund.getAmount(),
                refund.getStatus().name(), refund.getReason(), refund.getProviderRefundId(),
                refund.getProcessedAt(), refund.getCreatedAt());
    }
}
