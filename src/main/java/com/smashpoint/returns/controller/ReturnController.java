package com.smashpoint.returns.controller;

import com.smashpoint.order.beans.ReturnRequest;
import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.beans.ReturnView;
import com.smashpoint.returns.entities.*;
import com.smashpoint.returns.repository.*;
import com.smashpoint.returns.service.*;
import com.smashpoint.returns.service.ReturnService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/returns")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;
    private final CurrentUserService currentUserService;

    @PostMapping("/orders/{orderNumber}")
    public ResponseEntity<ReturnView> request(@PathVariable String orderNumber,
                                         @Valid @RequestBody ReturnRequest request) {
        return ResponseEntity.ok(returnService.request(currentUserService.requireCustomer(), orderNumber, request));
    }

    @GetMapping
    public ResponseEntity<List<ReturnView>> mine() {
        return ResponseEntity.ok(returnService.myReturns(currentUserService.requireCustomer()));
    }

    @GetMapping("/{returnNumber}")
    public ResponseEntity<ReturnView> detail(@PathVariable String returnNumber) {
        return ResponseEntity.ok(returnService.myReturn(currentUserService.requireCustomer(), returnNumber));
    }

    @PostMapping("/{returnNumber}/cancel")
    public ResponseEntity<ReturnView> cancel(@PathVariable String returnNumber) {
        return ResponseEntity.ok(returnService.cancel(currentUserService.requireCustomer(), returnNumber));
    }
}
