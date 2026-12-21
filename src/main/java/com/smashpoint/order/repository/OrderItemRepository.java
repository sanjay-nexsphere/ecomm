package com.smashpoint.order.repository;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderId(Long orderId);

    Optional<OrderItem> findByIdAndOrderId(Long id, Long orderId);

    @Query("select oi from OrderItem oi join oi.order o where o.user.id = :userId " +
            "and oi.product.id = :productId and o.deliveredAt is not null " +
            "and (oi.quantity - oi.cancelledQuantity - oi.returnedQuantity) > 0")
    List<OrderItem> findDeliveredItems(@Param("userId") Long userId, @Param("productId") Long productId);

    @Query("select oi from OrderItem oi join oi.order o where o.user.id = :userId " +
            "and o.deliveredAt is not null " +
            "and (oi.quantity - oi.cancelledQuantity - oi.returnedQuantity) > 0 " +
            "order by o.deliveredAt desc")
    List<OrderItem> findReviewableItems(@Param("userId") Long userId);

    @Query("select oi.product.id, coalesce(sum(oi.quantity), 0) from OrderItem oi " +
            "where oi.order.status in ('CONFIRMED','PACKED','SHIPPED','DELIVERED','RETURN_REQUESTED','RETURNED') " +
            "group by oi.product.id order by sum(oi.quantity) desc")
    List<Object[]> topProducts();
}
