package com.bankcards.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "transfers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transfer extends BaseEntity {
    @Id
    @GeneratedValue(
            strategy = GenerationType.SEQUENCE,
            generator = "transfer_seq_gen"
    )
    @SequenceGenerator(
            name = "transfer_seq_gen",
            sequenceName = "transfers_id_seq",
            allocationSize = 10
    )
    Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_card_id", nullable = false)
    Card fromCard;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_card_id", nullable = false)
    Card toCard;

    @Column(nullable = false, precision = 19, scale = 2)
    BigDecimal amount;
}
