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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional
public class CardService {
    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;
    private final CardNumberService cardNumberService;

    public CardResponse create(CreateCardRequest request) {
        User user = userRepository.findById(request.userId()).orElseThrow();
        String cardNumber = cardNumberService.generate();

        Card card = new Card();
        card.setUser(user);
        card.setOwnerName(request.ownerName());
        card.setEncryptedNumber(encryptionService.encrypt(cardNumber));
        card.setBalance(BigDecimal.ZERO);
        card.setStatus(CardStatus.ACTIVE);
        card.setExpirationDate(request.expirationDate());

        return toResponse(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getAll(Pageable pageable) {
        return cardRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public CardResponse getById(Long id) {
        Card card = cardRepository.findById(id).orElseThrow();
        return toResponse(card);
    }

    public void block(Long id) {
        Card card = cardRepository.findById(id).orElseThrow();
        card.setStatus(CardStatus.BLOCKED);
    }

    public void activate(Long id) {
        Card card = cardRepository.findById(id).orElseThrow();
        card.setStatus(CardStatus.ACTIVE);
    }

    public void delete(Long id) {
        cardRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Page<CardResponse> getMyCards(String username, Pageable pageable) {
        User user = userRepository.findByUsername(username).orElseThrow();
        return cardRepository.findByUserId(user.getId(), pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public CardResponse getMyCard(String username, Long cardId) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));
        Card card = cardRepository.findByIdAndUserId(cardId, user.getId())
                .orElseThrow(() -> new CardNotFoundException(cardId));
        return toResponse(card);
    }

    public void requestBlock(String username, Long cardId) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));
        Card card = cardRepository.findByIdAndUserId(cardId, user.getId())
                .orElseThrow(() -> new CardNotFoundException(cardId));

        if (card.getStatus() == CardStatus.BLOCKED) {
            throw new IllegalArgumentException("Card is already blocked");
        }

        card.setStatus(CardStatus.BLOCKED);
    }

    private CardResponse toResponse(Card card) {
        String number = encryptionService.decrypt(card.getEncryptedNumber());
        return new CardResponse(
                card.getId(),
                cardNumberService.mask(number),
                card.getOwnerName(),
                card.getExpirationDate(),
                card.getStatus(),
                card.getBalance()
        );
    }
}
