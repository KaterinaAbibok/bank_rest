package com.bankcards.service;

import com.bankcards.dto.TransferRequest;
import com.bankcards.dto.TransferResponse;
import com.bankcards.entity.Card;
import com.bankcards.entity.CardStatus;
import com.bankcards.entity.Transfer;
import com.bankcards.exception.CardNotActiveException;
import com.bankcards.exception.CardNotFoundException;
import com.bankcards.exception.InsufficientFundsException;
import com.bankcards.repository.CardRepository;
import com.bankcards.repository.TransferRepository;
import com.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TransferService {

    private final CardRepository cardRepository;
    private final TransferRepository transferRepository;
    private final UserRepository userRepository;

    public TransferResponse transfer(String username, TransferRequest request) {
        if (request.fromCardId().equals(request.toCardId())) {
            throw new IllegalArgumentException("Same card transfer not allowed");
        }

        Long userId = userRepository.findByUsername(username).orElseThrow().getId();

        Card from = cardRepository.findByIdAndUserId(request.fromCardId(), userId)
                .orElseThrow(() -> new CardNotFoundException(request.fromCardId()));

        Card to = cardRepository.findByIdAndUserId(request.toCardId(), userId)
                .orElseThrow(() -> new CardNotFoundException(request.toCardId()));

        if (from.getStatus() != CardStatus.ACTIVE || to.getStatus() != CardStatus.ACTIVE) {
            throw new CardNotActiveException();
        }

        if (from.getBalance().compareTo(request.amount()) < 0) {
            throw new InsufficientFundsException("Insufficient funds on card " + from.getId());
        }

        from.setBalance(from.getBalance().subtract(request.amount()));
        to.setBalance(to.getBalance().add(request.amount()));

        Transfer transfer = Transfer.builder()
                .fromCard(from)
                .toCard(to)
                .amount(request.amount())
                .build();

        transferRepository.save(transfer);

        return new TransferResponse(
                from.getId(),
                to.getId(),
                request.amount(),
                from.getBalance(),
                to.getBalance()
        );
    }

    @Transactional(readOnly = true)
    public Page<TransferResponse> getMyTransfers(String username, Pageable pageable) {
        return transferRepository.findByUsername(username, pageable)
                .map(t -> new TransferResponse(
                        t.getFromCard().getId(),
                        t.getToCard().getId(),
                        t.getAmount(),
                        t.getFromCard().getBalance(),
                        t.getToCard().getBalance()
                ));
    }
}
