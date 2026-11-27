package com.fxstock.fxstock.service;

import com.fxstock.fxstock.api.response.HoldingResponse;

import java.util.List;

public interface HoldingService {
    List<HoldingResponse> findByUsername(String username);

    HoldingResponse buy(String username, String symbol, Long quantity);

    HoldingResponse sell(String username, String symbol, Long quantity);
}
