package com.team109.javara.domain.mqtt.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.MemberLocation;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberLocationRepository;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.mqtt.service.MqttService;
import com.team109.javara.domain.mqtt.dto.DeviceLocationDto;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.WantedVehicleLocation;
import com.team109.javara.domain.vehicle.repository.WantedVehicleLocationRepository;
import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/*
    브로커에 subscribe하고 내용 받는 비즈니스 록직
 */
@Slf4j
@Component
public class MqttHandler {

    private static final String DATA_TOPIC_PREFIX = "/devices/publish/";
    private static final String ONLINE_TOPIC_PREFIX = "/devices/status/online/";
    private static final String DISCONNECT_TOPIC_PREFIX = "/devices/disconnect/";
    private final MqttService mqttService;

    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private MemberLocationRepository memberLocationRepository;
    @Autowired
    private WantedVehicleRepository wantedVehicleRepository;
    @Autowired
    private WantedVehicleLocationRepository wantedVehicleLocationRepository;

    public MqttHandler(MqttService mqttService) {
        this.mqttService = mqttService;
    }

    /*
     * 라즈베리파이가 발행하는 데이터 메시지 처리
     * mqttInputChannel(데이터 수신 채널)
     */
    @Transactional
    @ServiceActivator(inputChannel = "mqttInputChannel") // mqttInputChannel(데이터 수신 채널)
    public void handleMessage(Message<String> message) {
        String topic = (String) message.getHeaders().get("mqtt_receivedTopic");
        String payload = message.getPayload();
        log.debug("Received message from topic [{}]: {}", topic, payload);

        // 토픽 유효성 검사 및 deviceId 추출
        if (topic == null || !topic.startsWith(DATA_TOPIC_PREFIX)) {
            log.warn("메시지가 데이터 수신용이 아님: {}", topic);
            return;
        }

        //1. deviceId 추출
        String deviceId = topic.substring(DATA_TOPIC_PREFIX.length());

        if (deviceId.isEmpty()) {
            log.warn("엣지디바이스 id가 없어요 {}", topic);
            return;
        }

        try {
            //2. 페이로드 열기
            DeviceLocationDto deviceLocationDto = objectMapper.readValue(payload, DeviceLocationDto.class);

            if (deviceLocationDto.getLatitude() == null || deviceLocationDto.getLongitude() == null) {
                log.warn("getLatitude{}, getLongitude{}",deviceLocationDto.getLatitude(), deviceLocationDto.getLongitude());
                log.warn("위치 데이터가 없어요 [{}]. Payload: {}", deviceId, payload);
                return;
            }

            //3. deviceId로 Member 조회 (엣지 디바이스에서 publish 주소는 자신의 device id로 보냄)
            Optional<Member> memberOptional = memberRepository.findByEdgeDeviceId(deviceId); // 이 메소드가 MemberRepository에 있다고 가정
            if (memberOptional.isEmpty()) {
                log.error("해당 엣지디바이스 id의 사용자가 없어요 [{}].", deviceId);
                return;
            }

            Member member = memberOptional.get();
            Long memberId = member.getId();
            Role memberRole = member.getRole();

            MemberStatus reportedStatus  = deviceLocationDto.getMemberStatus();
            BigDecimal latitude = deviceLocationDto.getLatitude();
            BigDecimal longitude = deviceLocationDto.getLongitude();
            Long wantedVehicleId = deviceLocationDto.getWantedVehicleId();

            log.info("member{}, {}, {}, {}, {}, {} ",memberId, memberRole, reportedStatus , latitude, longitude, wantedVehicleId);

            //4-1 데이터 저장 분기 (수배차량)
            // (사용자) 사용자 role = USER 이거나, (경찰) 상태가 TRACKING/NOT_AVAILABLE 경우 -> 위치 추적만 함
            if (memberRole == Role.USER && wantedVehicleId != null) {
                log.info("Role is USER with wantedVehicleId. Saving to WantedVehicleLocation.");
                // WantedVehicleLocation 저장 로직

                WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId)
                        .orElseThrow(() -> {
                            log.error("WantedVehicle not found in DB with id [{}] reported by member [{}] (Device ID: {}). Cannot save location.",
                                    wantedVehicleId, memberId, deviceId);
                            throw new GlobalException(ErrorCode.WANTED_VEHICLE_NOT_FOUND, "수배 차량 정보를 찾을 수 없습니다. ID: " + wantedVehicleId);
                        });

                WantedVehicleLocation wantedVehicleLocation = new WantedVehicleLocation();
                wantedVehicleLocation.setLatitude(latitude);
                wantedVehicleLocation.setLongitude(longitude);
                wantedVehicleLocation.setReporterName(member.getName()); //신고한 사용자 name
                wantedVehicleLocation.setSightedAt(LocalDateTime.now()); //현재 시간으로 설정
                wantedVehicleLocation.setWantedVehicle(wantedVehicle);

                //db에 저장
                wantedVehicleLocationRepository.save(wantedVehicleLocation);
                log.info("Saved WantedVehicleLocation for vehicle [{}] reported by member [{}] ({})", wantedVehicleId, memberId, deviceId);

                //redis 필요시 추가

            }else if (memberRole == Role.POLICE) {
                if ((reportedStatus == MemberStatus.TRACKING || reportedStatus == MemberStatus.NOT_AVAILABLE) && wantedVehicleId != null) {
                    log.info("Role is POLICE, Status is TRACKING/NOT_AVAILABLE with wantedVehicleId. Saving to WantedVehicleLocation.");
                    // WantedVehicleLocation 저장 로직

                    WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId)
                            .orElseThrow(() -> {
                                log.error("WantedVehicle not found in DB with id [{}] reported by member [{}] (Device ID: {}). Cannot save location.",
                                        wantedVehicleId, memberId, deviceId);
                                throw new GlobalException(ErrorCode.WANTED_VEHICLE_NOT_FOUND, "수배 차량 정보를 찾을 수 없습니다. ID: " + wantedVehicleId);
                            });

                    WantedVehicleLocation wantedVehicleLocation = new WantedVehicleLocation();
                    wantedVehicleLocation.setLatitude(latitude);
                    wantedVehicleLocation.setLongitude(longitude);
                    wantedVehicleLocation.setReporterName(member.getName()); //신고한 사용자 name
                    wantedVehicleLocation.setSightedAt(LocalDateTime.now()); //현재 시간으로 설정
                    wantedVehicleLocation.setWantedVehicle(wantedVehicle);

                    //db에 저장
                    wantedVehicleLocationRepository.save(wantedVehicleLocation);
                    log.info("Saved WantedVehicleLocation for vehicle [{}] reported by member [{}] ({})", wantedVehicleId, memberId, deviceId);

                    //redis 필요시 추가

                } else if (reportedStatus == MemberStatus.ACTIVE) {
                    log.info("Role is POLICE, Status is ACTIVE. Saving to MemberLocation.");
                    // MemberLocation 저장/업데이트 로직 (이전에 수정한 findByMemberId 사용) ...

                    MemberLocation newLocation = new MemberLocation();
                    newLocation.setMemberId(member);
                    newLocation.setLatitude(latitude);
                    newLocation.setLongitude(longitude);


                    //db에 저장
                    memberLocationRepository.save(newLocation);
                    log.info("경찰 위치 저장함 [{}] ({})", memberId, deviceId);

                } else {
                    log.warn("POLICE location received but conditions not met for saving. Role: {}, Status: {}, WantedVehicleId: {}",
                            memberRole, reportedStatus, wantedVehicleId);

                }
            } else{
                    log.warn("Location received from non-USER/non-POLICE role or USER without wantedVehicleId. Ignoring. Role: {}", memberRole);
                }


        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON payload for topic [{}]. Payload: {}", topic, payload, e);
        } catch (Exception e) {
            log.error("Error processing MQTT message from topic [{}]. Payload: {}", topic, payload, e);
        }
    }




    /*
     * 장치 상태 변경 (온라인/오프라인) 메시지 처리 핸들러
     * deviceStatusInputChannel 채널
     */

    @ServiceActivator(inputChannel = "deviceStatusInputChannel")
    public void handleDeviceStatusMessage(Message<String> message) {
        String topic = (String) message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC);
        String payload = message.getPayload(); //페이로드에서 DISCONNECTED 수신
        log.debug("Received status message from topic [{}]: {}", topic, payload);

        if (topic == null) {
            log.warn("Received status message with null topic.");
            return;
        }

        try {
            // 장치 온라인 처리
            if (topic.startsWith(ONLINE_TOPIC_PREFIX)) {
                String deviceId = topic.substring(ONLINE_TOPIC_PREFIX.length());
                if (deviceId.isEmpty()) {
                    log.warn("deviceId없는데 online 메시지 받음: {}", topic);
                    return;
                }

                log.info("엣지디바이스 [{}] 상태 ONLINE.", deviceId);
                // MemberService에 온라인 처리 위임 (DB 상태 조회 및 명령 전송 등)
                mqttService.handleDeviceOnline(deviceId);

                // 비정상적인 연결 끊김 (LWT)
            } else if (topic.startsWith(DISCONNECT_TOPIC_PREFIX)) {
                String deviceId = topic.substring(DISCONNECT_TOPIC_PREFIX.length());
                if (deviceId.isEmpty()) {
                    log.warn("Received disconnect status message with empty deviceId in topic: {}", topic);
                    return;
                }
                log.warn("Device [{}] reported OFFLINE (LWT received). Payload: {}", deviceId, payload);
                // MemberService에 오프라인 처리 위임 (DB 상태 업데이트 등)
                mqttService.handleDeviceOffline(deviceId);

            } else {
                log.warn("Received message on status channel with unrecognized topic: {}", topic);
            }
        } catch (Exception e) {
            // MqttService 호출 중 발생할 수 있는 예외 처리
            log.error("Error processing device status message from topic [{}]. Error: {}", topic, e.getMessage(), e);
            // 필요시 추가적인 오류 처리 로직 (예: 관리자 알림)
        }
    }
}

