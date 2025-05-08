package com.team109.javara.global.sse.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SseEmitterService {

    // SSE 타임아웃 시간 (ms) - 필요에 따라 조절 (예: 30분)
    private static final Long DEFAULT_TIMEOUT = 30L * 60 * 1000;

    //  Map으로 policeId별 sseemitter 설정
    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * 클라이언트(경찰)를 위한 SseEmitter 생성 및 저장
     *
     * @param memberId 경찰 ID
     * @return 생성된 SseEmitter 객체
     */
    public SseEmitter createEmitter(Long memberId) {
        SseEmitter emitter = new SseEmitter(DEFAULT_TIMEOUT);
        this.emitters.put(memberId, emitter);
        log.info("New SSE emitter created for policeId: {}. Current emitters: {}", memberId, emitters.size());

        // 타임아웃 시 Emitter 제거
        emitter.onTimeout(() -> {
            log.info("SSE emitter timed out for policeId: {}", memberId);
            this.emitters.remove(memberId);
        });

        // 완료 시 Emitter 제거
        emitter.onCompletion(() -> {
            log.info("SSE emitter completed for policeId: {}", memberId);
            this.emitters.remove(memberId);
        });

        // 에러 시 Emitter 제거
        emitter.onError(e -> {
            log.error("SSE emitter error for policeId: {}", memberId, e);
            this.emitters.remove(memberId);
        });

        // 연결 확인용 초기 이벤트 전송 (선택 사항)
        try {
            emitter.send(SseEmitter.event()
                    .id(memberId + "_" + System.currentTimeMillis()) // 이벤트 ID
                    .name("connect") // 이벤트 이름 (클라이언트에서 구분용)
                    .data("SSE connection established for police: " + memberId)
                    .reconnectTime(10000)); // 재연결 시도 간격 (ms)
        } catch (IOException e) {
            log.error("Failed to send initial connect event for policeId: {}", memberId, e);
            emitter.completeWithError(e); // 에러 발생 시 즉시 완료 처리
        }

        return emitter;
    }

    /**
     * 특정 경찰에게 이벤트 전송
     * @param memberId 대상 경찰 ID
     * @param eventName 이벤트 이름 (예: "proximity-alert")
     * @param data 전송할 데이터 객체 (JSON으로 변환될 객체)
     */
    public void sendEventToPolice(Long memberId, String eventName, Object data) {
        SseEmitter emitter = this.emitters.get(memberId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .id(memberId + "_" + System.currentTimeMillis()) // 고유 ID 생성
                        .name(eventName) // 이벤트 이름 지정
                        .data(data) // 실제 데이터 (Spring이 자동으로 JSON 변환 시도)
                        .reconnectTime(10000)); // 클라이언트 재연결 시도 시간
                log.info("Sent event '{}' to policeId: {}", eventName, memberId);
            } catch (IOException | IllegalStateException e) {
                log.error("Failed to send event to policeId: {}. Removing emitter.", memberId, e);
                this.emitters.remove(memberId); // 문제 발생 시 제거
            }
        } else {
            log.warn("No active SSE emitter found for policeId: {}", memberId);
        }
    }

    // (선택 사항) 주기적인 Heartbeat 전송 스케줄러
    // 중간 프록시 등에 의해 연결이 끊기는 것을 방지
    // @Scheduled(fixedRate = 20000) // 예: 20초마다
    public void sendHeartbeat() {
        emitters.forEach((policeId, emitter) -> {
            try {
                emitter.send(SseEmitter.event().comment("keep-alive"));
                // log.debug("Sent heartbeat to policeId: {}", policeId);
            } catch (IOException | IllegalStateException e) {
                log.warn("Failed to send heartbeat to policeId: {}. Removing emitter.", policeId, e);
                this.emitters.remove(policeId);
            }
        });
    }


    //TODO 지워야함
    public void notifyToPoliceTest(Long id, Map<String, Object> eventDetails) { // id 타입을 String으로 변경
        log.debug("Attempting to send notification to ID: {}", id);
        try {
            String eventName = "notifyToPolice-alert";
            eventDetails.putIfAbsent("message", "notifyToPolice 성공!!!!!!!!"); // 기본 메시지 추가

            // String ID를 사용하는 sendEventToPolice 호출
            sendEventToPolice(id, eventName, eventDetails);
            log.info("Successfully sent event '{}' to ID: {}", eventName, id);

        } catch (Exception e) {
            log.error("Failed to send event via SseEmitterService for ID={}: {}", id, e.getMessage());

        }
    }
}