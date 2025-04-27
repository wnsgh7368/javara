package com.team109.javara.domain.mqtt.dto;

import com.team109.javara.domain.member.entity.enums.MemberStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder // 빌더 패턴 사용 가능
@NoArgsConstructor
@AllArgsConstructor
public class DeviceCommandDto {

    private String command; // 예: "UPDATE_STATUS", "START_TRACKING", "STOP_REPORTING"
    private Long memberId;
    private MemberStatus memberStatus; // 변경될 상태 값 (예: "ACTIVE", "INACTIVE", "TRACKING")
    private Long wantedVehicleId; // 추적 시작/종료 시 필요한 경우
}
