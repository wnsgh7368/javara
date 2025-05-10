package com.team109.javara.domain.location.repository;

import com.team109.javara.domain.location.entity.WantedVehicleLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WantedVehicleLocationRepository extends JpaRepository<WantedVehicleLocation, Long> {

    Optional<WantedVehicleLocation> findTopByWantedVehicle_WantedVehicleIdOrderBySightedAtDesc(Long wantedVehicleId);
}

