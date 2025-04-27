package com.team109.javara.domain.mqtt.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.mqtt.gateway.MqttMessageGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class MqttService {
    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MqttMessageGateway mqttMessageGateway; // MQTT 게이트웨이 주입

    @Autowired
    private ObjectMapper objectMapper; // JSON 변환기 주입

    private static final String COMMAND_TOPIC_URL = "/devices/command/%s";
    private static final String COMMAND_START_PUBLISHING = "START_LOCATION_PUBLISHING";
    private static final String COMMAND_STOP_PUBLISHING = "STOP_LOCATION_PUBLISHING"; // Or STANDBY
    private static final String COMMAND_UPDATE_CONFIG = "UPDATE_CONFIG";

    private static final String PAYLOAD_KEY_COMMAND = "command";
    private static final String PAYLOAD_KEY_MEMBER_STATUS = "memberStatus";
    private static final String PAYLOAD_KEY_WANTED_VEHICLE_ID = "wantedVehicleId";
    private static final String PAYLOAD_KEY_CONFIG_KEY = "configKey";
    private static final String PAYLOAD_KEY_CONFIG_VALUE = "configValue";
    private static final String PAYLOAD_KEY_EDGED_DEVICE_ID_KEY = "edgeDeviceId";

    /*
     * 장치가 온라인 상태가 되었을 때 호출됩니다. (MqttHandler에서 호출)
     * 장치의 현재 DB 상태를 기반으로 적절한 명령을 전송합니다.
     * 오프라인이었던 경우 상태를 INACTIVE로 변경합니다.
     */
    @Transactional // DB 상태 변경 가능성이 있으므로 트랜잭션 처리
    public void handleDeviceOnline(String deviceId) {
        log.info("Handling online status for device [{}].", deviceId);

        Optional<Member> memberOptional = memberRepository.findByEdgeDeviceId(deviceId);
        if (memberOptional.isEmpty()) {
            log.warn("Device [{}] reported online, but no matching member found in DB.", deviceId);
            return;
        }

        Member member = memberOptional.get();
        MemberStatus currentMemberStatus = member.getMemberStatus();

        //응답할 때 dto 대신 map 사용해서 추가적인 정보 전달가능
        Map<String, Object> payloadMap = new HashMap<>();
        payloadMap.put(PAYLOAD_KEY_MEMBER_STATUS, currentMemberStatus); // 현재 DB 상태를 전달하기 전 payload

        // 현재 DB 상태에 따라 명령 결정
        switch (currentMemberStatus) {
            case ACTIVE:
            case TRACKING:
            case NOT_AVAILABLE:
                // 보내기 시작
                payloadMap.put(PAYLOAD_KEY_COMMAND, COMMAND_START_PUBLISHING);
                break;
            default: // Inactive
                // 보내지 말기
                payloadMap.put(PAYLOAD_KEY_COMMAND, COMMAND_STOP_PUBLISHING); // inactive라서 위치정송 중단 명령
                log.info("명령 [{}]을 디바이스 [{}], 사용자 [{}], 현재상태 [{}].", COMMAND_STOP_PUBLISHING, deviceId, member.getId(), currentMemberStatus);
                break;
        }

        payloadMap.put(PAYLOAD_KEY_MEMBER_STATUS, currentMemberStatus);

        // MQTT 명령 전송
        sendGenericCommandToDevice(deviceId, payloadMap);
    }

    /*
     * 장치가 멈출때 불러짐 (MqttHandler에서 LWT 수신 시 호출)
     * 해당 장치와 연결된 멤버의 상태를 DB에서 OFFLINE으로 업데이트합니다.
     */
    @Transactional
    public void handleDeviceOffline(String deviceId) {
        log.warn("엣지 디바이스 장치가 OFFLINE [{}].", deviceId);

    }

    /*
     * 경찰 상태를 업데이트하고, 연결된 장치에 상태 변경에 따른 명령을 전송
     */
    @Transactional
    public void mqttUpdatePoliceStatus(Member member) {

        Long memberId = member.getId();
        String deviceId = member.getEdgeDeviceId();
        MemberStatus memberStatus = member.getMemberStatus();

        // deviceId가 없는 멤버는 상태만 변경하고 MQTT 전송은 시도하지 않음
        if (!StringUtils.hasText(deviceId)) {
            log.warn("Member [{}] status updated to [{}], but has no associated edge device ID. Cannot send MQTT command.", memberId, memberStatus);
            return;
        }
        // 3. 새 상태에 따른 MQTT 명령 페이로드 생성
        Map<String, Object> payloadMap = new HashMap<>();
        payloadMap.put(PAYLOAD_KEY_MEMBER_STATUS, memberStatus); // 새 상태를 전달


        switch (memberStatus) {
            case ACTIVE:
            case TRACKING:
            case NOT_AVAILABLE:
                payloadMap.put(PAYLOAD_KEY_COMMAND, COMMAND_START_PUBLISHING);
                log.info("Sending command [{}] to device [{}] for member [{}] due to status change to [{}]. Payload: {}", COMMAND_START_PUBLISHING, deviceId, memberId, memberStatus, payloadMap);
                break;
            default:
                payloadMap.put(PAYLOAD_KEY_COMMAND, COMMAND_STOP_PUBLISHING);
                log.info("Sending command [{}] to device [{}] for member [{}] due to status change to [{}]. Payload: {}", COMMAND_STOP_PUBLISHING, deviceId, memberId, memberStatus, payloadMap);
                break;
        }

        payloadMap.put(PAYLOAD_KEY_MEMBER_STATUS, memberStatus);

        // 4. MQTT 명령 전송 (일반화된 메소드 사용)
        sendGenericCommandToDevice(deviceId, payloadMap);
    }


    /*
     * 엣지디바이스 상태를 업데이트하고, 연결된 장치에 상태 변경에 따른 명령을 전송
     */
    @Transactional
    public void mqttUpdateEdgeDeviceId(Member member) {

        String newEdgeDeviceId = member.getEdgeDeviceId();

        // 3. 새 상태에 따른 MQTT 명령 페이로드 생성
        Map<String, Object> payloadMap = new HashMap<>();
        payloadMap.put(PAYLOAD_KEY_EDGED_DEVICE_ID_KEY, newEdgeDeviceId); // 새 상태를 전달

        // 4. MQTT 명령 전송
        sendGenericCommandToDevice(newEdgeDeviceId, payloadMap);
    }



    /*
     * 지정된 장치에 일반적인 Map 형태의 페이로드를 MQTT 명령으로 전송
     * JSON 직렬화 및 전송 오류를 처리
     */
    private void sendGenericCommandToDevice(String deviceId, Map<String, Object> payloadMap) {
        if (payloadMap == null || payloadMap.isEmpty()) {
            log.warn("Cannot send null or empty command payload map to device [{}].", deviceId);
            return;
        }
        if (!StringUtils.hasText(deviceId)) {
            log.error("Cannot send command, deviceId is empty or null.");
            // throw new IllegalArgumentException("Device ID cannot be empty for sending MQTT command.");
            return;
        }

        try {
            String payloadJson = objectMapper.writeValueAsString(payloadMap);
            String commandTopic = String.format(COMMAND_TOPIC_URL, deviceId);

            // MQTT 메시지 전송
            mqttMessageGateway.sendToMqtt(commandTopic, payloadJson);
            log.info("Successfully sent command [{}] with status [{}] to device [{}]",
                    payloadMap.get(PAYLOAD_KEY_COMMAND), payloadMap.get(PAYLOAD_KEY_MEMBER_STATUS), deviceId);

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize command payload map for device [{}]: {}. Error: {}", deviceId, payloadMap, e.getMessage(), e);
        } catch (Exception e) { // MqttException 등 MQTT 전송 관련 예외 포함
            log.error("Failed to send MQTT command to device [{}]. Payload Map: {}. Error: {}",
                    deviceId, payloadMap, e.getMessage(), e);
        }
    }

//    /*
//     * 멤버 관련 설정 변경 시 연결된 장치에 알림을 전송합니다. (Map 페이로드 사용)
//     */
//    public void notifyDeviceConfigurationChange(Long memberId, String configKey, Object configValue) {
//        log.info("Notifying configuration change for member [{}]: Key='{}', New Value='{}'", memberId, configKey, configValue);
//
//        Member member = memberRepository.findById(memberId)
//                .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND, "Member not found with id: " + memberId));
//
//        String deviceId = member.getEdgeDeviceId();
//        if (!StringUtils.hasText(deviceId)) {
//            log.warn("Member [{}] has no associated edge device ID. Cannot send config update notification for key '{}'.", memberId, configKey);
//            return;
//        }
//
//        if (member.getMemberStatus() == MemberStatus.INACTIVE) {
//            log.warn("Member [{}]'s device [{}] is INACTIVE. Skipping config update notification for key '{}'.", memberId, deviceId, configKey);
//            return;
//        }
//
//        // MQTT 명령 페이로드 Map 생성
//        Map<String, Object> payloadMap = new HashMap<>();
//        payloadMap.put(PAYLOAD_KEY_COMMAND, COMMAND_UPDATE_CONFIG);
//        payloadMap.put(PAYLOAD_KEY_CONFIG_KEY, configKey);
//        payloadMap.put(PAYLOAD_KEY_CONFIG_VALUE, configValue);
//
//        log.debug("Sending config update command to device [{}]: {}", deviceId, payloadMap);
//        sendGenericCommandToDevice(deviceId, payloadMap);
//    }
//


}
