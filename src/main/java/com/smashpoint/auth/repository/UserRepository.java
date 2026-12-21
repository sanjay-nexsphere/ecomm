package com.smashpoint.auth.repository;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.service.*;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByPhone(String phone);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    @Query("select u from User u where u.deletedAt is null and " +
            "(lower(u.email) = lower(:identifier) or u.phone = :identifier)")
    Optional<User> findActiveByIdentifier(@Param("identifier") String identifier);

    @Query("select u from User u where u.deletedAt is null and " +
            "(:q is null or lower(u.name) like lower(concat('%', :q, '%')) " +
            "or lower(u.email) like lower(concat('%', :q, '%')) " +
            "or u.phone like concat('%', :q, '%')) " +
            "and (:role is null or :role member of u.roles) " +
            "and (:enabled is null or u.enabled = :enabled) order by u.createdAt desc")
    org.springframework.data.domain.Page<User> adminSearch(@Param("q") String q,
                                                           @Param("role") Role role,
                                                           @Param("enabled") Boolean enabled,
                                                           org.springframework.data.domain.Pageable pageable);

    long countByRolesContaining(Role role);

    @Query("select count(u) from User u where u.deletedAt is null and u.createdAt >= :from and u.createdAt < :to")
    long countCreatedBetween(@Param("from") java.time.Instant from,
                             @Param("to") java.time.Instant to);

    @Query("select u from User u where u.deletedAt is null and u.id = :id")
    Optional<User> findActiveById(@Param("id") Long id);

    @Query("select count(u) from User u where u.deletedAt is null")
    long countActive();

    @Query("select distinct u from User u join u.roles r where u.deletedAt is null and r in :roles")
    List<User> findByRoleIn(@Param("roles") Collection<Role> roles);
}
