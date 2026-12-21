package com.smashpoint.inventory.repository;

import com.smashpoint.inventory.beans.*;
import com.smashpoint.inventory.controller.*;
import com.smashpoint.inventory.entities.*;
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.service.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    List<Warehouse> findByActiveTrueOrderByPriorityAsc();

    boolean existsByCodeIgnoreCase(String code);
}
