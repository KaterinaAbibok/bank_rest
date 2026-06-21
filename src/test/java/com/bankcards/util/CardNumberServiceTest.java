package com.bankcards.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("CardNumberService Tests")
class CardNumberServiceTest {

    private CardNumberService cardNumberService;

    @BeforeEach
    void setUp() {
        cardNumberService = new CardNumberService();
    }

    @Test
    @DisplayName("Should generate 16-digit card number")
    void testGenerateCardNumber() {
        // When
        String cardNumber = cardNumberService.generate();

        // Then
        assertThat(cardNumber).hasSize(16);
        assertThat(cardNumber).matches("\\d{16}");
    }

    @Test
    @DisplayName("Should generate card number starting with 4000")
    void testCardNumberPrefix() {
        // When
        String cardNumber = cardNumberService.generate();

        // Then
        assertThat(cardNumber).startsWith("4000");
    }

    @Test
    @DisplayName("Should generate unique card numbers")
    void testUniqueCardNumbers() {
        // When
        String card1 = cardNumberService.generate();
        String card2 = cardNumberService.generate();
        String card3 = cardNumberService.generate();

        // Then
        assertThat(card1).isNotEqualTo(card2);
        assertThat(card1).isNotEqualTo(card3);
        assertThat(card2).isNotEqualTo(card3);
    }

    @Test
    @DisplayName("Should mask card number showing only last 4 digits")
    void testMaskCardNumber() {
        // Given
        String cardNumber = "4000123456789012";

        // When
        String masked = cardNumberService.mask(cardNumber);

        // Then
        assertThat(masked).isEqualTo("**** **** **** 9012");
    }

    @Test
    @DisplayName("Should mask card number correctly regardless of format")
    void testMaskVariousFormats() {
        // When
        String masked1 = cardNumberService.mask("1234567890123456");
        String masked2 = cardNumberService.mask("4000111122223333");

        // Then
        assertThat(masked1).isEqualTo("**** **** **** 3456");
        assertThat(masked2).isEqualTo("**** **** **** 3333");
    }

    @Test
    @DisplayName("Should format masked number with spaces")
    void testMaskFormatting() {
        // Given
        String cardNumber = "4000123456789012";

        // When
        String masked = cardNumberService.mask(cardNumber);

        // Then
        assertThat(masked.split(" ")).hasSize(4);
        assertThat(masked).matches("\\*{4} \\*{4} \\*{4} \\d{4}");
    }
}
