package com.team109.javara.domain.vehicle.dto;

import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class WantedVehicleResponseDto {
    private Long wantedVehicleId;
    private String wantedVehicleNumber;
    private String caseNumber;
    private String crimeType;
    private String ownerName;
    private WantedVehicleStatus wantedVehicleStatus;
    private String notes;
    private LocalDateTime createdAt;

    public static WantedVehicleResponseDto fromEntity(WantedVehicle vehicle) {
        return WantedVehicleResponseDto.builder()
                .wantedVehicleId(vehicle.getWantedVehicleId())
                .wantedVehicleNumber(vehicle.getWantedVehicleNumber())
                .caseNumber(vehicle.getCaseNumber())
                .crimeType(vehicle.getCrimeType())
                .ownerName(vehicle.getOwnerName())
                .wantedVehicleStatus(vehicle.getWantedVehicleStatus())
                .notes(vehicle.getNotes())
                .createdAt(vehicle.getCreatedAt())
                .build();
    }

}
