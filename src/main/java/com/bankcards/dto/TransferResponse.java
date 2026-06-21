package com.bankcards.dto;

import java.math.BigDecimal;

public record TransferResponse(
        Long fromCardId,
        Long toCardId,
        BigDecimal amount,
        BigDecimal fromBalance,
        BigDecimal toBalance
) {}
