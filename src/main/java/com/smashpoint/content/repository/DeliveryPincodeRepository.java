package com.smashpoint.content.repository;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.entities.DeliveryPincode;
import com.smashpoint.content.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryPincodeRepository extends JpaRepository<DeliveryPincode, Long> {

    Optional<DeliveryPincode> findByPincodeAndActiveTrue(String pincode);

    Optional<DeliveryPincode> findByPincode(String pincode);

    List<DeliveryPincode> findAllByOrderByPincodeAsc();

    boolean existsByPincodeAndIdNot(String pincode, Long id);

    boolean existsByWarehouseId(Long warehouseId);
}
