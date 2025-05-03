package com.team109.javara.domain.vehicle.dto;
import com.team109.javara.domain.image.entity.Image;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.WantedVehicleLocation;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Builder
public class AppWantedVehicleResponseDto {
    private Long wantedVehicleId;
    private String wantedVehicleNumber;
    private String caseNumber;
    private String crimeType;
    private String ownerName;
    private WantedVehicleStatus wantedVehicleStatus;
    private String notes;
    private LocalDateTime createdAt;
    private List<String> imageUrls;
    //위도 경도
    private BigDecimal latitude;
    private BigDecimal longitude;


    // Entity -> DTO 변환 메서드
    public static AppWantedVehicleResponseDto fromEntity(WantedVehicle wantedVehicle) {
        return AppWantedVehicleResponseDto.builder()
                .wantedVehicleId(wantedVehicle.getWantedVehicleId())
                .wantedVehicleNumber(wantedVehicle.getWantedVehicleNumber())
                .caseNumber(wantedVehicle.getCaseNumber())
                .crimeType(wantedVehicle.getCrimeType())
                .ownerName(wantedVehicle.getOwnerName())
                .notes(wantedVehicle.getNotes())
                .wantedVehicleStatus(wantedVehicle.getWantedVehicleStatus())
                .createdAt(wantedVehicle.getCreatedAt())
                .imageUrls(wantedVehicle.getImages().stream()
                        .map(Image::getImageUrl)
                        .collect(Collectors.toList()))
                .latitude(
                        wantedVehicle.getLocations().stream()
                                .max(Comparator.comparing(WantedVehicleLocation::getSightedAt))
                                .map(WantedVehicleLocation::getLatitude)
                                .orElse(null)
                )
                .longitude(
                        wantedVehicle.getLocations().stream()
                                .max(Comparator.comparing(WantedVehicleLocation::getSightedAt))
                                .map(WantedVehicleLocation::getLatitude)
                                .orElse(null)
                )
                .build();
    }
}