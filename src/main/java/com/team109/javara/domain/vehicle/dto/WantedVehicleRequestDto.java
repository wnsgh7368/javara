package com.team109.javara.domain.vehicle.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WantedVehicleRequestDto {

    @NotBlank(message = "수배차량 번호는 필수 항목입니다.")
    private String wantedVehicleNumber;

    @NotBlank(message = "사건 번호는 필수 항목입니다.")
    private String caseNumber;

    @NotBlank(message = "범죄 유형은 필수 항목입니다.")
    private String crimeType;

    @NotBlank(message = "피해자 성함은 필수 항목입니다.")
    private String ownerName;
    private String notes;
}