package com.incentivepay.api.web.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TierDto(@NotNull BigDecimal minAmount, BigDecimal maxAmount, @NotNull BigDecimal rate) {
}
