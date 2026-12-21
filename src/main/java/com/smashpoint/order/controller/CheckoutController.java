package com.smashpoint.order.controller;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.CheckoutRequest;
import com.smashpoint.order.beans.CheckoutResponse;
import com.smashpoint.order.beans.QuoteRequest;
import com.smashpoint.order.beans.QuoteResponse;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.CheckoutService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final CurrentUserService currentUserService;

    @PostMapping("/quote")
    public ResponseEntity<QuoteResponse> quote(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken,
            @Valid @RequestBody QuoteRequest request) {
        AuthUser auth = currentUserService.currentOrNull();
        return ResponseEntity.ok(checkoutService.quote(auth, cartToken, request));
    }

    @PostMapping
    public ResponseEntity<CheckoutResponse> checkout(
            @RequestHeader(value = "X-Cart-Token", required = false) String cartToken,
            @Valid @RequestBody CheckoutRequest request) {
        AuthUser auth = currentUserService.current();
        return ResponseEntity.ok(checkoutService.checkout(auth, cartToken, request));
    }
}
