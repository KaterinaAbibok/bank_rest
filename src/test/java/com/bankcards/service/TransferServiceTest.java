package com.bankcards.service;

import com.bankcards.dto.TransferRequest;
import com.bankcards.dto.TransferResponse;
import com.bankcards.entity.Card;
import com.bankcards.entity.CardStatus;
import com.bankcards.entity.Transfer;
import com.bankcards.entity.User;
import com.bankcards.exception.CardNotActiveException;
import com.bankcards.exception.CardNotFoundException;
import com.bankcards.exception.InsufficientFundsException;
import com.bankcards.repository.CardRepository;
import com.bankcards.repository.TransferRepository;
import com.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TransferService Tests")
class TransferServiceTest {
    @Mock
    private CardRepository cardRepository;
    @Mock
    private TransferRepository transferRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private TransferService transferService;

    private User testUser;
    private Card fromCard;
    private Card toCard;
    private TransferRequest validRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        fromCard = new Card();
        fromCard.setId(1L);
        fromCard.setUser(testUser);
        fromCard.setBalance(new BigDecimal("1000.00"));
        fromCard.setStatus(CardStatus.ACTIVE);
        fromCard.setEncryptedNumber("encrypted123");
        fromCard.setOwnerName("Test User");
        fromCard.setExpirationDate(LocalDate.now().plusYears(1));

        toCard = new Card();
        toCard.setId(2L);
        toCard.setUser(testUser);
        toCard.setBalance(new BigDecimal("500.00"));
        toCard.setStatus(CardStatus.ACTIVE);
        toCard.setEncryptedNumber("encrypted456");
        toCard.setOwnerName("Test User");
        toCard.setExpirationDate(LocalDate.now().plusYears(1));

        validRequest = new TransferRequest(1L, 2L, new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Should successfully transfer money between cards")
    void testSuccessfulTransfer() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        TransferResponse response = transferService.transfer("testuser", validRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.fromCardId()).isEqualTo(1L);
        assertThat(response.toCardId()).isEqualTo(2L);
        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(response.fromBalance()).isEqualByComparingTo(new BigDecimal("900.00"));
        assertThat(response.toBalance()).isEqualByComparingTo(new BigDecimal("600.00"));

        assertThat(fromCard.getBalance()).isEqualByComparingTo(new BigDecimal("900.00"));
        assertThat(toCard.getBalance()).isEqualByComparingTo(new BigDecimal("600.00"));

        verify(transferRepository).save(any(Transfer.class));
    }

    @Test
    @DisplayName("Should throw exception when transferring to same card")
    void testSameCardTransfer() {
        // Given
        TransferRequest sameCardRequest = new TransferRequest(1L, 1L, new BigDecimal("100.00"));

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", sameCardRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Same card transfer not allowed");

        verify(cardRepository, never()).findByIdAndUserId(anyLong(), anyLong());
        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when source card has insufficient funds")
    void testInsufficientFunds() {
        // Given
        fromCard.setBalance(new BigDecimal("50.00"));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Insufficient funds on card 1");

        verify(transferRepository, never()).save(any());
        assertThat(fromCard.getBalance()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(toCard.getBalance()).isEqualByComparingTo(new BigDecimal("500.00"));
    }

    @Test
    @DisplayName("Should throw exception when source card is not found")
    void testSourceCardNotFound() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotFoundException.class);

        verify(cardRepository, never()).findByIdAndUserId(2L, 1L);
        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when destination card is not found")
    void testDestinationCardNotFound() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotFoundException.class);

        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when source card is blocked")
    void testSourceCardBlocked() {
        // Given
        fromCard.setStatus(CardStatus.BLOCKED);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotActiveException.class);

        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when destination card is blocked")
    void testDestinationCardBlocked() {
        // Given
        toCard.setStatus(CardStatus.BLOCKED);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotActiveException.class);

        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when source card is expired")
    void testSourceCardExpired() {
        // Given
        fromCard.setStatus(CardStatus.EXPIRED);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotActiveException.class);

        verify(transferRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should correctly update balances with decimal amounts")
    void testDecimalAmountTransfer() {
        // Given
        TransferRequest decimalRequest = new TransferRequest(1L, 2L, new BigDecimal("123.45"));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        TransferResponse response = transferService.transfer("testuser", decimalRequest);

        // Then
        assertThat(fromCard.getBalance()).isEqualByComparingTo(new BigDecimal("876.55"));
        assertThat(toCard.getBalance()).isEqualByComparingTo(new BigDecimal("623.45"));
        assertThat(response.fromBalance()).isEqualByComparingTo(new BigDecimal("876.55"));
        assertThat(response.toBalance()).isEqualByComparingTo(new BigDecimal("623.45"));
    }

    @Test
    @DisplayName("Should allow transfer of entire balance")
    void testTransferEntireBalance() {
        // Given
        TransferRequest fullBalanceRequest = new TransferRequest(1L, 2L, new BigDecimal("1000.00"));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(toCard));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // When
        TransferResponse response = transferService.transfer("testuser", fullBalanceRequest);

        // Then
        assertThat(fromCard.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(toCard.getBalance()).isEqualByComparingTo(new BigDecimal("1500.00"));
        assertThat(response.fromBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should throw exception when cards belong to different user")
    void testCardsBelongToDifferentUser() {
        // Given
        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setUsername("anotheruser");

        toCard.setUser(anotherUser);

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> transferService.transfer("testuser", validRequest))
                .isInstanceOf(CardNotFoundException.class);

        verify(transferRepository, never()).save(any());
    }
}
