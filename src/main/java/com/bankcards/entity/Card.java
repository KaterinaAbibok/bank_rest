package com.bankcards.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Card extends BaseEntity {
    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "card_seq_gen"
    )
    @SequenceGenerator(
            name = "card_seq_gen",
            sequenceName = "cards_id_seq",
            allocationSize = 1
    )
    Long id;
    String encryptedNumber;
    String ownerName;
    LocalDate expirationDate;

    @Enumerated(EnumType.STRING)
    CardStatus status;
    BigDecimal balance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    User user;
}
