package com.bankcards.scheduler;

import com.bankcards.repository.CardRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
@Slf4j
public class CardExpirationScheduler {
    private final CardRepository cardRepository;

    @Scheduled(cron = "0 0 1 * * *")
    @Transactional
    public void markExpiredCards() {
        int updated = cardRepository.markExpiredCards(LocalDate.now());
        log.info("Updated {} cards", updated);
    }
}
