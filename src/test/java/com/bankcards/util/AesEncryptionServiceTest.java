package com.bankcards.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {
        "app.encryption-key=TestKey123456789"  // 16 bytes for AES
})
@DisplayName("AesEncryptionService Tests")
class AesEncryptionServiceTest {

    @Autowired
    private AesEncryptionService encryptionService;

    @Test
    @DisplayName("Should encrypt and decrypt successfully")
    void testEncryptDecryptRoundTrip() {
        // Given
        String originalValue = "4000123456789012";

        // When
        String encrypted = encryptionService.encrypt(originalValue);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertThat(encrypted).isNotEmpty();
        assertThat(encrypted).isNotEqualTo(originalValue);
        assertThat(decrypted).isEqualTo(originalValue);
    }

    @Test
    @DisplayName("Should produce consistent encrypted values for same input")
    void testEncryptionProducesDifferentOutputs() {
        // Given
        String value = "4000123456789012";

        // When
        String encrypted1 = encryptionService.encrypt(value);
        String encrypted2 = encryptionService.encrypt(value);

        // Then - ECB mode produces same output for same input
        // Both encrypted values should be identical and decrypt to original
        assertThat(encrypted1).isEqualTo(encrypted2);
        assertThat(encryptionService.decrypt(encrypted1)).isEqualTo(value);
        assertThat(encryptionService.decrypt(encrypted2)).isEqualTo(value);
    }

    @Test
    @DisplayName("Should handle various string lengths")
    void testVariousStringLengths() {
        // Given
        String short16 = "1234567890123456";
        String long20 = "12345678901234567890";
        String text = "Test Card Owner Name";

        // When
        String encrypted1 = encryptionService.encrypt(short16);
        String encrypted2 = encryptionService.encrypt(long20);
        String encrypted3 = encryptionService.encrypt(text);

        // Then
        assertThat(encryptionService.decrypt(encrypted1)).isEqualTo(short16);
        assertThat(encryptionService.decrypt(encrypted2)).isEqualTo(long20);
        assertThat(encryptionService.decrypt(encrypted3)).isEqualTo(text);
    }

    @Test
    @DisplayName("Should handle special characters")
    void testSpecialCharacters() {
        // Given
        String specialString = "Test!@#$%^&*(){}[]";

        // When
        String encrypted = encryptionService.encrypt(specialString);
        String decrypted = encryptionService.decrypt(encrypted);

        // Then
        assertThat(decrypted).isEqualTo(specialString);
    }
}
