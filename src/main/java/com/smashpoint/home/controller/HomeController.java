package com.smashpoint.home.controller;

import com.smashpoint.home.beans.*;
import com.smashpoint.home.beans.HomeResponse;
import com.smashpoint.home.service.*;
import com.smashpoint.home.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    @GetMapping
    public ResponseEntity<HomeResponse> home() {
        return ResponseEntity.ok(homeService.home());
    }
}
