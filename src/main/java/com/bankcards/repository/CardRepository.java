package com.bankcards.repository;

import com.bankcards.entity.Card;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    Page<Card> findByUserId(Long userId, Pageable pageable);

    Optional<Card> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("""
    update Card c
       set c.status = 'EXPIRED'
     where c.status = 'ACTIVE'
       and c.expirationDate < :today
""")
    int markExpiredCards(LocalDate today);
}
