package com.smashpoint.order.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.AdminNoteRequest;
import com.smashpoint.order.beans.AdminStatusRequest;
import com.smashpoint.order.beans.OrderListItem;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.OrderService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_STAFF','CUSTOMER_SUPPORT','FINANCE')")
public class AdminOrderController {

    private final OrderService orderService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<OrderListItem>> search(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(orderService.adminSearch(status, q, from, to, page, size));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderView> order(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.adminOrder(orderNumber));
    }

    @PostMapping("/{orderNumber}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','INVENTORY_STAFF','CUSTOMER_SUPPORT')")
    public ResponseEntity<OrderView> status(@PathVariable String orderNumber,
                                      @Valid @RequestBody AdminStatusRequest request) {
        return ResponseEntity.ok(orderService.adminStatus(orderNumber, request, actor().name()));
    }

    @PutMapping("/{orderNumber}/note")
    public ResponseEntity<OrderView> note(@PathVariable String orderNumber,
                                    @Valid @RequestBody AdminNoteRequest request) {
        return ResponseEntity.ok(orderService.adminNote(orderNumber, request.note(), actor().name()));
    }

    @GetMapping("/{orderNumber}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable String orderNumber) {
        return OrderController.download(orderService.adminInvoice(orderNumber));
    }

    @GetMapping("/{orderNumber}/packing-slip")
    public ResponseEntity<byte[]> packingSlip(@PathVariable String orderNumber) {
        return OrderController.download(orderService.adminPackingSlip(orderNumber));
    }

    @GetMapping("/{orderNumber}/pick-list")
    public ResponseEntity<byte[]> pickList(@PathVariable String orderNumber) {
        return OrderController.download(orderService.adminPickList(orderNumber));
    }

    private AuthUser actor() {
        return currentUserService.current();
    }
}
