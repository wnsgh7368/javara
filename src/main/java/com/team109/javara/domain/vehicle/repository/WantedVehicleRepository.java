package com.team109.javara.domain.vehicle.repository;

import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WantedVehicleRepository extends JpaRepository<WantedVehicle, Long> {

    boolean existsByCaseNumberAndWantedVehicleIdNot(String caseNumber, Long wantedVehicleId);

}
