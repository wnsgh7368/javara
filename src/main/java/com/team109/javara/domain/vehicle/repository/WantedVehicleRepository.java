package com.team109.javara.domain.vehicle.repository;

import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WantedVehicleRepository extends JpaRepository<WantedVehicle, Long> {
    List<WantedVehicle> findAllByOrderByCreatedAtDesc();
    Optional<WantedVehicle> findByWantedVehicleNumber(String wantedVehicleNumber);
    boolean existsByCaseNumber(String caseNumber);

    //경찰의 경우
    List<WantedVehicle> findByTasks_AssignedMember_Id(Long memberId);
    //해당 사용자가 발견한 수배차량중 특정 status
    List<WantedVehicle> findByTasks_AssignedMember_IdAndWantedVehicleStatus(Long memberId, WantedVehicleStatus status);

    //일반 사용자 경우
    List<WantedVehicle> findByLocations_ReporterName(String reporterName);

    boolean existsByCaseNumberAndWantedVehicleIdNot(String caseNumber, Long wantedVehicleId);

}
