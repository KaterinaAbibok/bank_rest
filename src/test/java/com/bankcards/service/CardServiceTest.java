package com.bankcards.service;

import com.bankcards.dto.CardResponse;
import com.bankcards.dto.CreateCardRequest;
import com.bankcards.entity.Card;
import com.bankcards.entity.CardStatus;
import com.bankcards.entity.User;
import com.bankcards.exception.CardNotFoundException;
import com.bankcards.exception.UserNotFoundException;
import com.bankcards.repository.CardRepository;
import com.bankcards.repository.UserRepository;
import com.bankcards.util.CardNumberService;
import com.bankcards.util.EncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CardService Tests")
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EncryptionService encryptionService;
    @Mock
    private CardNumberService cardNumberService;
    @InjectMocks
    private CardService cardService;

    private User testUser;
    private Card testCard;
    private CreateCardRequest createRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        testCard = new Card();
        testCard.setId(1L);
        testCard.setUser(testUser);
        testCard.setEncryptedNumber("encrypted1234567890123456");
        testCard.setOwnerName("Test User");
        testCard.setBalance(new BigDecimal("1000.00"));
        testCard.setStatus(CardStatus.ACTIVE);
        testCard.setExpirationDate(LocalDate.now().plusYears(2));

        createRequest = new CreateCardRequest(
                1L,
                "Test User",
                LocalDate.now().plusYears(2)
        );
    }

    @Test
    @DisplayName("Should create card successfully")
    void testCreateCard() {
        // Given
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(cardNumberService.generate()).thenReturn("4000123456789012");
        when(encryptionService.encrypt("4000123456789012")).thenReturn("encrypted1234567890123456");
        when(cardRepository.save(any(Card.class))).thenReturn(testCard);
        when(encryptionService.decrypt("encrypted1234567890123456")).thenReturn("4000123456789012");
        when(cardNumberService.mask("4000123456789012")).thenReturn("**** **** **** 9012");
        // When
        CardResponse response = cardService.create(createRequest);
        // Then
        assertThat(response).isNotNull();
        assertThat(response.holderName()).isEqualTo("Test User");
        assertThat(response.status()).isEqualTo(CardStatus.ACTIVE);
        assertThat(response.balance()).isEqualByComparingTo(new BigDecimal("1000.00"));

        verify(cardRepository).save(any(Card.class));
        verify(encryptionService).encrypt("4000123456789012");
    }

    @Test
    @DisplayName("Should block card successfully")
    void testBlockCard() {
        // Given
        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        // When
        cardService.block(1L);
        // Then
        assertThat(testCard.getStatus()).isEqualTo(CardStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should activate card successfully")
    void testActivateCard() {
        // Given
        testCard.setStatus(CardStatus.BLOCKED);
        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        // When
        cardService.activate(1L);
        // Then
        assertThat(testCard.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Should get user's own card successfully")
    void testGetMyCard() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testCard));
        when(encryptionService.decrypt("encrypted1234567890123456")).thenReturn("4000123456789012");
        when(cardNumberService.mask("4000123456789012")).thenReturn("**** **** **** 9012");
        // When
        CardResponse response = cardService.getMyCard("testuser", 1L);
        // Then
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.holderName()).isEqualTo("Test User");
        assertThat(response.cardNumber()).isEqualTo("**** **** **** 9012");
    }

    @Test
    @DisplayName("Should throw exception when getting card of another user")
    void testGetMyCardNotOwned() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.empty());
        // When / Then
        assertThatThrownBy(() -> cardService.getMyCard("testuser", 1L))
                .isInstanceOf(CardNotFoundException.class);
    }

    @Test
    @DisplayName("Should request block for own card successfully")
    void testRequestBlock() {
        // Given
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testCard));
        // When
        cardService.requestBlock("testuser", 1L);
        // Then
        assertThat(testCard.getStatus()).isEqualTo(CardStatus.BLOCKED);
    }

    @Test
    @DisplayName("Should throw exception when requesting block for already blocked card")
    void testRequestBlockAlreadyBlocked() {
        // Given
        testCard.setStatus(CardStatus.BLOCKED);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testCard));

        // When / Then
        assertThatThrownBy(() -> cardService.requestBlock("testuser", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Card is already blocked");
    }

    @Test
    @DisplayName("Should delete card successfully")
    void testDeleteCard() {
        // Given
        doNothing().when(cardRepository).deleteById(1L);
        // When
        cardService.delete(1L);
        // Then
        verify(cardRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Should get all cards with pagination")
    void testGetAllCards() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Card> cardPage = new PageImpl<>(List.of(testCard));
        when(cardRepository.findAll(pageable)).thenReturn(cardPage);
        when(encryptionService.decrypt(anyString())).thenReturn("4000123456789012");
        when(cardNumberService.mask(anyString())).thenReturn("**** **** **** 9012");
        // When
        Page<CardResponse> result = cardService.getAll(pageable);
        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getContent().get(0).id()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Should get user's cards with pagination")
    void testGetMyCards() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Card> cardPage = new PageImpl<>(List.of(testCard));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(cardRepository.findByUserId(1L, pageable)).thenReturn(cardPage);
        when(encryptionService.decrypt(anyString())).thenReturn("4000123456789012");
        when(cardNumberService.mask(anyString())).thenReturn("**** **** **** 9012");
        // When
        Page<CardResponse> result = cardService.getMyCards("testuser", pageable);
        // Then
        assertThat(result).hasSize(1);
        assertThat(result.getContent().get(0).holderName()).isEqualTo("Test User");
    }

    @Test
    @DisplayName("Should throw exception when user not found")
    void testUserNotFound() {
        // Given
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        // When / Then
        assertThatThrownBy(() -> cardService.getMyCard("unknown", 1L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("User not found: unknown");
    }

    @Test
    @DisplayName("Should mask card number in response")
    void testCardNumberMasking() {
        // Given
        when(cardRepository.findById(1L)).thenReturn(Optional.of(testCard));
        when(encryptionService.decrypt("encrypted1234567890123456")).thenReturn("4000123456789012");
        when(cardNumberService.mask("4000123456789012")).thenReturn("**** **** **** 9012");
        // When
        CardResponse response = cardService.getById(1L);
        // Then
        assertThat(response.cardNumber()).isEqualTo("**** **** **** 9012");
        verify(encryptionService).decrypt("encrypted1234567890123456");
        verify(cardNumberService).mask("4000123456789012");
    }
}
