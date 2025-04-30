//package com.team109.javara.domain.webSocket.controller;
//
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.team109.javara.domain.member.entity.Member;
//import com.team109.javara.domain.member.entity.MemberLocation;
//import com.team109.javara.domain.member.entity.enums.MemberStatus;
//import com.team109.javara.domain.member.entity.enums.Role;
//import com.team109.javara.domain.member.repository.MemberLocationRepository;
//import com.team109.javara.domain.member.repository.MemberRepository;
//import com.team109.javara.domain.mqtt.dto.DeviceLocationDto;
//import com.team109.javara.domain.vehicle.entity.WantedVehicle;
//import com.team109.javara.domain.vehicle.entity.WantedVehicleLocation;
//import com.team109.javara.domain.vehicle.repository.WantedVehicleLocationRepository;
//import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
//import com.team109.javara.domain.webSocket.service.WebSocketService;
//import com.team109.javara.global.common.exception.ErrorCode;
//import com.team109.javara.global.common.exception.GlobalException;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.messaging.handler.annotation.DestinationVariable;
//import org.springframework.messaging.handler.annotation.MessageMapping;
//import org.springframework.messaging.handler.annotation.Payload;
//import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
//import org.springframework.stereotype.Controller;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.time.LocalDateTime;
//import java.util.Optional;
//
//@Controller
//@RequiredArgsConstructor
//@Slf4j
//public class DeviceWebSocketController {
//
//    private final WebSocketService webSocketService; // Renamed from MqttService
//    private final ObjectMapper objectMapper;
//    private final MemberRepository memberRepository;
//    private final MemberLocationRepository memberLocationRepository;
//    private final WantedVehicleRepository wantedVehicleRepository;
//    private final WantedVehicleLocationRepository wantedVehicleLocationRepository;
//
//    // --- Receiving Data (Replaces inboundAdapter & MqttHandler.handleMessage) ---
//    // Client sends messages to "/app/devices/publish/{deviceId}"
//    @MessageMapping("/devices/publish")
//    @Transactional
//    public void handleDeviceData(@Payload String payloadString, SimpMessageHeaderAccessor headerAccessor) {
//        String sessionId = headerAccessor.getSessionId();
//
//        // 3. Retrieve deviceId using the sessionId from the WebSocketService
//        String deviceId = webSocketService.getDeviceIdForSession(sessionId)
//                .orElse(null); // Get deviceId associated with this session
//
//        if (deviceId == null) {
//            log.error("Cannot process message from session [{}]: No associated device ID found. Disconnecting?", sessionId);
//            // Consider how to handle this - maybe close the session if deviceId is mandatory
//            return;
//        }
//
//        log.debug("Received data via WebSocket from device [{}], session [{}], payload: {}", deviceId, sessionId, payloadString);
//
//
//        try {
//            // 1. 페이로드 열기 (Payload is already String, deserialize)
//            DeviceLocationDto deviceLocationDto = objectMapper.readValue(payloadString, DeviceLocationDto.class);
//
//            if (deviceLocationDto.getLatitude() == null || deviceLocationDto.getLongitude() == null) {
//                log.warn("Location data missing for device [{}]. Payload: {}", deviceId, payloadString);
//                return;
//            }
//
//            // 2. deviceId로 Member 조회
//            Optional<Member> memberOptional = memberRepository.findByEdgeDeviceId(deviceId);
//            if (memberOptional.isEmpty()) {
//                log.error("No member found for edge device ID [{}]. Cannot process location.", deviceId);
//                // Optionally send an error back to the client?
//                return;
//            }
//
//            Member member = memberOptional.get();
//            Long memberId = member.getId();
//            Role memberRole = member.getRole();
//
//            MemberStatus reportedStatus = deviceLocationDto.getMemberStatus();
//            BigDecimal latitude = deviceLocationDto.getLatitude();
//            BigDecimal longitude = deviceLocationDto.getLongitude();
//            Long wantedVehicleId = deviceLocationDto.getWantedVehicleId();
//
//            log.info("Processing location for member [{}], role [{}], status [{}], lat [{}], lon [{}], wantedId [{}] from device [{}]",
//                    memberId, memberRole, reportedStatus, latitude, longitude, wantedVehicleId, deviceId);
//
//            // 3. 데이터 저장 분기 (Logic copied from MqttHandler.handleMessage)
//            // (Make sure Role, MemberStatus enums are correctly imported/defined)
//            if (memberRole == Role.USER && wantedVehicleId != null) {
//                log.info("Role is USER with wantedVehicleId. Saving to WantedVehicleLocation.");
//                saveWantedVehicleLocation(latitude, longitude, member.getName(), wantedVehicleId, memberId, deviceId);
//            } else if (memberRole == Role.POLICE) {
//                if ((reportedStatus == MemberStatus.TRACKING || reportedStatus == MemberStatus.NOT_AVAILABLE) && wantedVehicleId != null) {
//                    log.info("Role is POLICE, Status is TRACKING/NOT_AVAILABLE with wantedVehicleId. Saving to WantedVehicleLocation.");
//                    saveWantedVehicleLocation(latitude, longitude, member.getName(), wantedVehicleId, memberId, deviceId);
//                } else if (reportedStatus == MemberStatus.ACTIVE) {
//                    log.info("Role is POLICE, Status is ACTIVE. Saving to MemberLocation.");
//                    saveMemberLocation(member, latitude, longitude, memberId, deviceId);
//                } else {
//                    log.warn("POLICE location received but conditions not met for saving. Role: {}, Status: {}, WantedVehicleId: {}, Device: {}",
//                            memberRole, reportedStatus, wantedVehicleId, deviceId);
//                }
//            } else {
//                log.warn("Location received from non-USER/non-POLICE role or USER without wantedVehicleId. Ignoring. Role: {}, Device: {}",
//                        memberRole, deviceId);
//            }
//
//            // TODO: Optional - Broadcast the received location if needed?
//            // Example: webSocketService.broadcastLocationUpdate(deviceId, deviceLocationDto);
//
//        } catch (JsonProcessingException e) {
//            log.error("Failed to parse JSON payload for device [{}]. Payload: {}. Error: {}", deviceId, payloadString, e.getMessage(), e);
//        } catch (GlobalException e) { // Catch specific exceptions
//            log.error("Business logic error processing location for device [{}]: {}", deviceId, e.getMessage());
//            // Handle specific errors, maybe send error message back
//        }
//        catch (Exception e) {
//            log.error("Unexpected error processing WebSocket message from device [{}]. Payload: {}. Error: {}", deviceId, payloadString, e.getMessage(), e);
//        }
//    }
//
//    // Helper methods extracted from handleMessage for clarity
//    private void saveWantedVehicleLocation(BigDecimal latitude, BigDecimal longitude, String reporterName, Long wantedVehicleId, Long memberId, String deviceId) {
//        WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId)
//                .orElseThrow(() -> {
//                    log.error("WantedVehicle not found in DB with id [{}] reported by member [{}] (Device ID: {}). Cannot save location.",
//                            wantedVehicleId, memberId, deviceId);
//                    // Consider sending an error response back to the client if possible
//                    return new GlobalException(ErrorCode.WANTED_VEHICLE_NOT_FOUND, "수배 차량 정보를 찾을 수 없습니다. ID: " + wantedVehicleId);
//                });
//
//        WantedVehicleLocation wantedVehicleLocation = new WantedVehicleLocation();
//        wantedVehicleLocation.setLatitude(latitude);
//        wantedVehicleLocation.setLongitude(longitude);
//        wantedVehicleLocation.setReporterName(reporterName);
//        wantedVehicleLocation.setSightedAt(LocalDateTime.now());
//        wantedVehicleLocation.setWantedVehicle(wantedVehicle);
//
//        wantedVehicleLocationRepository.save(wantedVehicleLocation);
//        log.info("Saved WantedVehicleLocation for vehicle [{}] reported by member [{}] ({})", wantedVehicleId, memberId, deviceId);
//    }
//
//    private void saveMemberLocation(Member member, BigDecimal latitude, BigDecimal longitude, Long memberId, String deviceId) {
//        MemberLocation newLocation = new MemberLocation();
//        newLocation.setMemberId(member); // Assuming relation is mapped correctly
//        newLocation.setLatitude(latitude);
//        newLocation.setLongitude(longitude);
//
//        memberLocationRepository.save(newLocation);
//        log.info("Saved MemberLocation for member [{}] ({})", memberId, deviceId);
//    }
//
//
//    // --- Receiving Status (Replaced by Connection Listeners - see below) ---
//    // We don't need a specific @MessageMapping for online/offline status anymore.
//    // This will be handled by WebSocket connection/disconnection events.
//}