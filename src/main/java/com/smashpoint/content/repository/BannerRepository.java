package com.smashpoint.content.repository;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.entities.Banner;
import com.smashpoint.content.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BannerRepository extends JpaRepository<Banner, Long> {

    @Query("select b from Banner b where b.active = true and " +
            "(b.startsAt is null or b.startsAt <= CURRENT_TIMESTAMP) and " +
            "(b.endsAt is null or b.endsAt >= CURRENT_TIMESTAMP) order by b.position asc")
    List<Banner> findActive();
}
