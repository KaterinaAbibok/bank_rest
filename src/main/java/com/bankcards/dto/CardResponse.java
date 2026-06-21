package com.bankcards.dto;

import com.bankcards.entity.CardStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CardResponse(
        Long id,
        String cardNumber,
        String holderName,
        LocalDate expirationDate,
        CardStatus status,
        BigDecimal balance
) {
}
