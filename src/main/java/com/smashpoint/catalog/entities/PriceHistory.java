package com.smashpoint.catalog.entities;

import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "price_history", indexes = {
        @Index(name = "idx_price_variant", columnList = "variant_id"),
        @Index(name = "idx_price_created", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
public class PriceHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    private long oldPrice;
    private long newPrice;
    private long oldMrp;
    private long newMrp;

    @Column(length = 120)
    private String changedBy;

    @Column(length = 300)
    private String reason;

    public static PriceHistory of(ProductVariant variant, long oldPrice, long oldMrp,
                                  long newPrice, long newMrp, String changedBy, String reason) {
        PriceHistory history = new PriceHistory();
        history.setVariant(variant);
        history.setOldPrice(oldPrice);
        history.setOldMrp(oldMrp);
        history.setNewPrice(newPrice);
        history.setNewMrp(newMrp);
        history.setChangedBy(changedBy);
        history.setReason(reason);
        return history;
    }
}
