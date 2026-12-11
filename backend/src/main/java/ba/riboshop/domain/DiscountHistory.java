package ba.riboshop.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "discount_history")
@Getter
@Setter
@NoArgsConstructor
public class DiscountHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(precision = 5, scale = 2)
    private BigDecimal oldPercent;

    @Column(precision = 5, scale = 2)
    private BigDecimal newPercent;

    @Column(precision = 12, scale = 2)
    private BigDecimal oldAmount;

    @Column(precision = 12, scale = 2)
    private BigDecimal newAmount;

    private Instant oldStartsAt;
    private Instant newStartsAt;
    private Instant oldEndsAt;
    private Instant newEndsAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by")
    private UserAccount changedBy;

    @Column(length = 255)
    private String note;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
