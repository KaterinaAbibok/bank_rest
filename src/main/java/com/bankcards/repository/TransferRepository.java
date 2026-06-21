package com.bankcards.repository;

import com.bankcards.entity.Transfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    @Query("""
        SELECT t FROM Transfer t
        WHERE t.fromCard.user.username = :username
           OR t.toCard.user.username = :username
    """)
    Page<Transfer> findByUsername(String username, Pageable pageable);
}
