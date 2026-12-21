package com.smashpoint.auth.repository;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Address;
import com.smashpoint.auth.service.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByUserIdOrderByDefaultShippingDescCreatedAtDesc(Long userId);

    long countByUserId(Long userId);
}
