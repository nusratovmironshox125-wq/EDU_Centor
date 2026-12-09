package uz.educentor.billing.tariff.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.AuditableEntity;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Monthly price of a group from {@code validFrom} (YYYY-MM) on; overrides the course price (ADR 0006).
 */
@Getter
@Setter
@Entity
@Table(name = "tariffs")
public class Tariff extends AuditableEntity {

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "monthly_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyPrice;

    @Column(name = "valid_from", nullable = false, length = 7)
    private String validFrom;

    @Column(name = "note", length = 500)
    private String note;
}
