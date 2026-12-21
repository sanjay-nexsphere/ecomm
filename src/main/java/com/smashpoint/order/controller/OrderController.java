package com.smashpoint.order.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.CancelOrderRequest;
import com.smashpoint.order.beans.InvoiceDownload;
import com.smashpoint.order.beans.LineCancelRequest;
import com.smashpoint.order.beans.OrderListItem;
import com.smashpoint.order.beans.OrderNoteRequest;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.beans.TrackRequest;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.OrderService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<OrderListItem>> myOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        AuthUser auth = currentUserService.requireCustomer();
        return ResponseEntity.ok(orderService.myOrders(auth, page, size));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderView> order(@PathVariable String orderNumber) {
        return ResponseEntity.ok(orderService.myOrder(currentUserService.requireCustomer(), orderNumber));
    }

    @PostMapping("/track")
    public ResponseEntity<OrderView> track(@Valid @RequestBody TrackRequest request) {
        return ResponseEntity.ok(orderService.track(request.orderNumber(), request.contact()));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<OrderView> cancel(@PathVariable String orderNumber,
                                      @Valid @RequestBody CancelOrderRequest request) {
        return ResponseEntity.ok(orderService.cancel(currentUserService.requireCustomer(), orderNumber, request.reason()));
    }

    @PostMapping("/{orderNumber}/items/{itemId}/cancel")
    public ResponseEntity<OrderView> cancelLine(@PathVariable String orderNumber, @PathVariable Long itemId,
                                          @Valid @RequestBody LineCancelRequest request) {
        return ResponseEntity.ok(orderService.cancelLine(currentUserService.requireCustomer(), orderNumber, itemId, request));
    }

    @PutMapping("/{orderNumber}/note")
    public ResponseEntity<OrderView> note(@PathVariable String orderNumber,
                                    @Valid @RequestBody OrderNoteRequest request) {
        return ResponseEntity.ok(orderService.addCustomerNote(currentUserService.requireCustomer(), orderNumber, request));
    }

    @GetMapping("/{orderNumber}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable String orderNumber,
                                          @RequestParam(required = false) String contact) {
        InvoiceDownload download = orderService.invoice(
                currentUserService.currentOrNull(), orderNumber, contact);
        return download(download);
    }

    static ResponseEntity<byte[]> download(InvoiceDownload file) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file.bytes());
    }
}
