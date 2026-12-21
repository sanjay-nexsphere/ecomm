package com.smashpoint.inventory.repository;

import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.entities.*;
import com.smashpoint.inventory.entities.Inventory;
import com.smashpoint.inventory.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByVariantIdAndWarehouseId(Long variantId, Long warehouseId);

    List<Inventory> findByVariantId(Long variantId);

    List<Inventory> findByWarehouseId(Long warehouseId);

    @Query("select i from Inventory i join fetch i.variant v join fetch i.warehouse w " +
            "where (:q is null or lower(v.sku) like lower(concat('%', :q, '%')) " +
            "or lower(v.product.name) like lower(concat('%', :q, '%'))) " +
            "and (:warehouseId is null or w.id = :warehouseId) " +
            "and (:lowOnly = false or (i.onHand - i.reserved) <= i.lowStockThreshold) " +
            "order by (i.onHand - i.reserved) asc")
    List<Inventory> search(@Param("q") String q, @Param("warehouseId") Long warehouseId,
                           @Param("lowOnly") boolean lowOnly);

    @Query("select coalesce(sum(i.onHand - i.reserved), 0) from Inventory i where i.variant.id = :variantId")
    long availableForVariant(@Param("variantId") Long variantId);

    @Query("select i.onHand, i.reserved from Inventory i where i.id = :id")
    Object[] currentValues(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query("update Inventory i set i.reserved = i.reserved + :qty " +
            "where i.id = :id and (i.onHand - i.reserved) >= :qty")
    int tryReserve(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("update Inventory i set i.onHand = i.onHand - :qty, i.reserved = i.reserved - :qty " +
            "where i.id = :id and i.reserved >= :qty and i.onHand >= :qty")
    int commitReserved(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("update Inventory i set i.reserved = i.reserved - :qty " +
            "where i.id = :id and i.reserved >= :qty")
    int releaseReserved(@Param("id") Long id, @Param("qty") int qty);

    @Query("select i from Inventory i where i.variant.active = true and " +
            "(i.onHand - i.reserved) <= i.lowStockThreshold and i.variant.product.active = true " +
            "order by (i.onHand - i.reserved) asc")
    List<Inventory> findLowStock();

    @Query("select count(i) from Inventory i where (i.onHand - i.reserved) <= i.lowStockThreshold")
    long countLowStock();
}
