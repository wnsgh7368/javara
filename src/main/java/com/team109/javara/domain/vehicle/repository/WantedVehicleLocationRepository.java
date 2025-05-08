package com.team109.javara.domain.vehicle.repository;

import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.WantedVehicleLocation;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WantedVehicleLocationRepository extends JpaRepository<WantedVehicleLocation, Long> {

}
