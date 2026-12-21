package com.smashpoint.order.repository;

import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Shipment;
import com.smashpoint.order.service.*;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    Optional<Shipment> findByOrderId(Long orderId);
}
