package com.bankcards.controller;

import com.bankcards.entity.Card;
import com.bankcards.entity.CardStatus;
import com.bankcards.entity.Role;
import com.bankcards.entity.User;
import com.bankcards.repository.CardRepository;
import com.bankcards.repository.UserRepository;
import com.bankcards.util.EncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
@DisplayName("TransferController Integration Tests")
class TransferControllerIT {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private CardRepository cardRepository;
    @Autowired
    private EncryptionService encryptionService;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private User testUser;
    private Card card1;
    private Card card2;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        cardRepository.deleteAll();
        userRepository.deleteAll();

        // Create test user
        testUser = new User();
        testUser.setUsername("testuser");
        testUser.setPassword(passwordEncoder.encode("password"));
        testUser.setRole(Role.USER);
        testUser = userRepository.save(testUser);

        // Create first card
        card1 = new Card();
        card1.setUser(testUser);
        card1.setEncryptedNumber(encryptionService.encrypt("4000123456789012"));
        card1.setOwnerName("Test User");
        card1.setBalance(new BigDecimal("1000.00"));
        card1.setStatus(CardStatus.ACTIVE);
        card1.setExpirationDate(LocalDate.now().plusYears(2));
        card1 = cardRepository.save(card1);

        // Create second card
        card2 = new Card();
        card2.setUser(testUser);
        card2.setEncryptedNumber(encryptionService.encrypt("4000987654321098"));
        card2.setOwnerName("Test User");
        card2.setBalance(new BigDecimal("500.00"));
        card2.setStatus(CardStatus.ACTIVE);
        card2.setExpirationDate(LocalDate.now().plusYears(2));
        card2 = cardRepository.save(card2);
    }

    @Test
    @DisplayName("Should transfer successfully between user's cards")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testSuccessfulTransfer() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 100.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromCardId").value(card1.getId()))
                .andExpect(jsonPath("$.toCardId").value(card2.getId()))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.fromBalance").value(900.00))
                .andExpect(jsonPath("$.toBalance").value(600.00));
    }

    @Test
    @DisplayName("Should return 400 for invalid amount - null")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testInvalidAmountNull() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Validation failed")));
    }

    @Test
    @DisplayName("Should return 400 for invalid amount - negative")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testInvalidAmountNegative() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": -50.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Validation failed")));
    }

    @Test
    @DisplayName("Should return 400 for invalid amount - zero")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testInvalidAmountZero() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 0.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 409 for insufficient funds")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testInsufficientFunds() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 2000.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Insufficient funds")));
    }

    @Test
    @DisplayName("Should return 400 when transferring to same card")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testSameCardTransfer() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 100.00
                }
                """, card1.getId(), card1.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Same card transfer not allowed"));
    }

    @Test
    @DisplayName("Should return 409 when source card is blocked")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testBlockedSourceCard() throws Exception {
        card1.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card1);

        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 100.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should get transfer history successfully")
    @WithMockUser(username = "testuser", roles = {"USER"})
    void testGetTransferHistory() throws Exception {
        // First make a transfer
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 100.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(transferJson));

        // Then get history
        mockMvc.perform(get("/api/transfers/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("Should require authentication for transfers")
    void testTransferRequiresAuth() throws Exception {
        String transferJson = String.format("""
                {
                    "fromCardId": %d,
                    "toCardId": %d,
                    "amount": 100.00
                }
                """, card1.getId(), card2.getId());

        mockMvc.perform(post("/api/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should require authentication for transfer history")
    void testTransferHistoryRequiresAuth() throws Exception {
        mockMvc.perform(get("/api/transfers/my"))
                .andExpect(status().isUnauthorized());
    }
}
