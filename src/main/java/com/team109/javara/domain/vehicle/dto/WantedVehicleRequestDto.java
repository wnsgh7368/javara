    package com.team109.javara.domain.vehicle.dto;

    import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
    import lombok.Getter;
    import lombok.Setter;

    @Getter
    @Setter
    public class WantedVehicleRequestDto {
        private String wantedVehicleNumber;
        private String caseNumber;
        private String crimeType;
        private String ownerName;
        private WantedVehicleStatus wantedVehicleStatus;
        private String notes;
    }
