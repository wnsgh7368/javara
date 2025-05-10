package com.team109.javara.domain.webSocket.service;

import com.team109.javara.domain.location.entity.PoliceLocation;
import com.team109.javara.domain.location.entity.WantedVehicleLocation;
import com.team109.javara.domain.location.repository.PoliceLocationRepository;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.location.repository.WantedVehicleLocationRepository;
import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
import com.team109.javara.domain.webSocket.dto.DeviceLocationDto;
import com.team109.javara.domain.webSocket.dto.SessionCommand;
import com.team109.javara.domain.webSocket.registry.SessionRegistry;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

//메시지 처리 및 /sub/{deviceId} 푸시
@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketService {
    @Autowired
    private SessionRegistry sessionRegistry;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private WantedVehicleRepository wantedVehicleRepository;

    @Autowired
    private WantedVehicleLocationRepository wantedVehicleLocationRepository;

    @Autowired
    private PoliceLocationRepository policeLocationRepository;

    private final SimpMessagingTemplate messagingTemplate;

    private final CommandService commandService;


    /** 디바이스 최초 연결 시 초기 상태 푸시 */
    public void initializeMemberStatus(String deviceId) {
        log.info("▶ init status for {}", deviceId);
        messagingTemplate.convertAndSend("/topic/" + deviceId,
                Map.of("memberStatus", "INITIALIZED"));
    }

    /** 위치 처리 후 ACK 푸시 */
    public void processLocation(String deviceId, DeviceLocationDto deviceLocationDto) {
        SessionCommand stopCommand = new SessionCommand();
        try {
            log.info("▶ process location for {}", deviceLocationDto.getEdgeDeviceId());
            // TODO: DB 저장/비즈니스 로직

            if (deviceLocationDto.getLatitude() == null || deviceLocationDto.getLongitude() == null) {
                log.warn("Location data missing for device [{}]", deviceId);
                return;
            }
            Optional<Member> memberOptional = memberRepository.findByEdgeDeviceId(deviceId);
            if (memberOptional.isEmpty()) {
                log.warn("Device [{}] connected via WebSocket, but no matching member found.", deviceId);
                // Maybe send a configuration error message back?
                return;
            }

            Member member = memberOptional.get();
            Long memberId = member.getId();
            Role memberRole = member.getRole();
            MemberStatus memberStatus = member.getMemberStatus();

            BigDecimal latitude = deviceLocationDto.getLatitude();
            BigDecimal longitude = deviceLocationDto.getLongitude();
            Long wantedVehicleId = deviceLocationDto.getWantedVehicleId();
            log.info("Processing location for member [{}], role [{}], status [{}], lat [{}], lon [{}], wantedId [{}] from device [{}]",
                    memberId, memberRole, memberStatus, latitude, longitude, wantedVehicleId, deviceId);

            // 3. 데이터 저장 분기 (Logic copied from MqttHandler.handleMessage)
            // (Make sure Role, MemberStatus enums are correctly imported/defined)
            if (memberRole == Role.USER && wantedVehicleId != null) {
                log.info("Role [USER] 수배차량 [{}]. WantedVehicleLocation에 저장",wantedVehicleId);
                saveWantedVehicleLocation(latitude, longitude, member.getReporterName(), wantedVehicleId, memberId, deviceId);
            } else if (memberRole == Role.POLICE) {
                if ((memberStatus == MemberStatus.TRACKING || memberStatus == MemberStatus.NOT_AVAILABLE) && wantedVehicleId != null) {
                    log.info("Role [POLICE] Status [TRACKING,NOT_AVAILABLE] 수배차량 [{}]. WantedVehicleLocation에 저장",wantedVehicleId);
                    saveWantedVehicleLocation(latitude, longitude, member.getReporterName(), wantedVehicleId, memberId, deviceId);
                } else if (memberStatus == MemberStatus.ACTIVE) {
                    log.info("Role [POLICE] Status [ACTIVE]. PoliceLocation에 저장");
                    saveMemberLocation(member, latitude, longitude, memberId, deviceId);
                } else {
                    stopCommand.setCommand("stop");
                    log.warn("POLICE location received but conditions not met for saving. Role: {}, Status: {}, WantedVehicleId: {}, Device: {}",
                            memberRole, memberStatus, wantedVehicleId, deviceId);
                }
            } else {
                stopCommand.setCommand("stop");
                log.warn("Location received from non-USER/non-POLICE role or USER without wantedVehicleId. Ignoring. Role: {}, Device: {}",
                        memberRole, deviceId);
            }
        }

        catch (
         GlobalException e) { // Catch specific exceptions
        log.error("Business logic error processing location for device [{}]: {}", deviceId, e.getMessage());
        // Handle specific errors, maybe send error message back
    }
        catch (Exception e) {
        log.error("Unexpected error processing WebSocket message from device [{}].  Error: {}", deviceId, e.getMessage(), e);
    }

    }

    private void saveWantedVehicleLocation(BigDecimal latitude, BigDecimal longitude, String reporterName, Long wantedVehicleId, Long memberId, String deviceId) {
        WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId)
                .orElseThrow(() -> {
                    log.error("WantedVehicle not found in DB with id [{}] reported by member [{}] (Device ID: {}). Cannot save location.",
                            wantedVehicleId, memberId, deviceId);
                    SessionCommand stopCommand = new SessionCommand();
                    stopCommand.setCommand("stop");
                    commandService.sendCommandToDevice(deviceId, stopCommand);
                    return new GlobalException(ErrorCode.WANTED_VEHICLE_NOT_FOUND, "수배 차량 정보를 찾을 수 없습니다. ID: " + wantedVehicleId);
                });

        WantedVehicleLocation wantedVehicleLocation = new WantedVehicleLocation();
        wantedVehicleLocation.setLatitude(latitude);
        wantedVehicleLocation.setLongitude(longitude);
        wantedVehicleLocation.setReporterName(reporterName);
        wantedVehicleLocation.setSightedAt(LocalDateTime.now());
        wantedVehicleLocation.setWantedVehicle(wantedVehicle);

        wantedVehicleLocationRepository.save(wantedVehicleLocation);
        log.info("Saved WantedVehicleLocation for vehicle [{}] reported by member [{}] ({})", wantedVehicleId, memberId, deviceId);
    }

    private void saveMemberLocation(Member member, BigDecimal latitude, BigDecimal longitude, Long memberId, String deviceId) {
        PoliceLocation newLocation = new PoliceLocation();
        newLocation.setMemberId(member); // Assuming relation is mapped correctly
        newLocation.setLatitude(latitude);
        newLocation.setLongitude(longitude);

        policeLocationRepository.save(newLocation);
        log.info("Saved PoliceLocation for member [{}] ({})", memberId, deviceId);
    }

    //TODO 아래 삭제
////////////////////////////////////////////////////////////////////

    /** 멤버 상태 변경 시 내부에서 호출 */
    public void updateMemberStatus(Long memberId , MemberStatus newStatus) {
        Member member = memberRepository.findById(memberId).get();
        String deviceId;

        try{
            deviceId = member.getEdgeDeviceId();
            log.info("▶ update status {} -> {}", deviceId, newStatus);
        } catch (NullPointerException e) {
            throw new GlobalException(ErrorCode.MEMBER_NOT_FOUND, "사용자 못찾음 id: " + memberId);
        }


        Role role = member.getRole();

        SessionCommand command = new SessionCommand();
        if(role == Role.POLICE){
            log.info("경찰임");
            switch (newStatus) {
                case ACTIVE:
                    command.setCommand("active");
                    break;
                case TRACKING:
                case NOT_AVAILABLE:
                    command.setCommand("wanted");
                    break;
                default: // INACTIVE, OFFLINE etc.
                    command.setCommand("stop");
                    break;
            }
        }else if(role == Role.USER){
            log.info("일반인임");
            if (newStatus == MemberStatus.USER) {
                command.setCommand("user");
            }else{
                command.setCommand("stop");
            }
        }

        sendCommandToDevice(deviceId, command);
    }

    public void updateDeviceId(Long memberId, String newDeviceId) {
        Member member = memberRepository.findById(memberId)
            .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND, "사용자 못찾음 id: " + memberId));

        String oldDeviceId = member.getEdgeDeviceId();
        log.info("▶ update device ID {} -> {}", oldDeviceId, newDeviceId);

        // 1. 기존 디바이스에 stop 명령 전송
        if (oldDeviceId != null) {
            SessionCommand stopCommand = new SessionCommand();
            stopCommand.setCommand("stop");
            sendCommandToDevice(oldDeviceId, stopCommand);
            log.info("Sent stop command to old device {}", oldDeviceId);
        }

        // 2. member의 deviceId 업데이트 (MemberService에서 수행)

        // 3. 새 디바이스에 현재 상태에 따른 명령 전송
        MemberStatus currentStatus = member.getMemberStatus();
        Role role = member.getRole();
        
        SessionCommand newCommand = new SessionCommand();
        if (role == Role.POLICE) {
            switch (currentStatus) {
                case ACTIVE:
                    newCommand.setCommand("active");
                    break;
                case TRACKING:
                case NOT_AVAILABLE:
                    newCommand.setCommand("wanted");
                    break;
                default:
                    newCommand.setCommand("stop");
                    break;
            }
        } else if (role == Role.USER) {
            if (currentStatus == MemberStatus.USER) {
                newCommand.setCommand("user");
            } else {
                newCommand.setCommand("stop");
            }
        }

        sendCommandToDevice(newDeviceId, newCommand);
        log.info("Sent initial command to new device {} with status {}", newDeviceId, currentStatus);
    }

    public void sendCommandToDevice(String deviceId, SessionCommand command) {
        String sessionId = sessionRegistry.getSessionId(deviceId);
        if (sessionId != null) {
            messagingTemplate.convertAndSendToUser(sessionId, "/topic/device/command", command, createHeaders(sessionId)); //전송이 안되던 이유가 header가 없어서 https://puzzle-making.tistory.com/291
            log.info("Sent command '{}' to device {} (session {})", command, deviceId, sessionId);

        } else {
            log.warn("No session found for device {}", deviceId);
        }
    }

    private MessageHeaders createHeaders(String sessionId) {
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor
                .create(SimpMessageType.MESSAGE);
        headerAccessor.setSessionId(sessionId);
        headerAccessor.setLeaveMutable(true);
        return headerAccessor.getMessageHeaders();

    }


}
