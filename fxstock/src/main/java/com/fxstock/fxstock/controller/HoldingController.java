package com.fxstock.fxstock.controller;

import com.fxstock.fxstock.api.Result;
import com.fxstock.fxstock.api.request.TradeRequest;
import com.fxstock.fxstock.api.response.HoldingResponse;
import com.fxstock.fxstock.security.LoginInterceptor;
import com.fxstock.fxstock.security.LoginRequired;
import com.fxstock.fxstock.service.HoldingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.List;

/** The logged-in user's portfolio: list, buy and sell. */
@LoginRequired
@RestController
@RequestMapping("/holdings")
public class HoldingController {

    private final HoldingService holdingService;

    public HoldingController(HoldingService holdingService) {
        this.holdingService = holdingService;
    }

    @GetMapping
    public Result<List<HoldingResponse>> list(
            @SessionAttribute(LoginInterceptor.SESSION_USER) String currentUser) {
        return Result.success(holdingService.findByUsername(currentUser));
    }

    @PostMapping("/buy")
    public Result<HoldingResponse> buy(
            @SessionAttribute(LoginInterceptor.SESSION_USER) String currentUser,
            @Valid @RequestBody TradeRequest request) {
        return Result.success(holdingService.buy(currentUser, request.symbol(), request.quantity()));
    }

    @PostMapping("/sell")
    public Result<HoldingResponse> sell(
            @SessionAttribute(LoginInterceptor.SESSION_USER) String currentUser,
            @Valid @RequestBody TradeRequest request) {
        return Result.success(holdingService.sell(currentUser, request.symbol(), request.quantity()));
    }
}
