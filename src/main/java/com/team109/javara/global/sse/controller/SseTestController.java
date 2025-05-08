package com.team109.javara.global.sse.controller;

import com.team109.javara.global.sse.service.SseEmitterService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;
@Slf4j
@RestController
@RequestMapping("/test/sse")
@RequiredArgsConstructor
public class SseTestController {

    private final SseEmitterService sseEmitterService;

    @Operation(summary = "테스트용 이거 사용")
    @GetMapping(value = "/connect/{id}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> connectTest(@PathVariable Long id) {

        try {
            SseEmitter emitter = sseEmitterService.createEmitter(id);
            log.info("SSE emitter created successfully for policeId: {}", id);
            return ResponseEntity.ok(emitter);
        } catch (Exception e) {
            log.error("Error creating SSE emitter for policeId: {}", id, e);
            return ResponseEntity.status(500).build();
        }
    }

    @Operation(summary = "특정 ID에게 알림 발송 트리거 ")
    @GetMapping(value = "/notify/{id}") // produces 제거, 반환 타입 변경
    public ResponseEntity<String> notifyTest(@PathVariable Long id) {
        log.info("Notification trigger request received for ID: {}", id);
        Map<String, Object> eventDetails = new HashMap<>();
        eventDetails.put("description", "테스트 알림 from Controller"); // 키 이름 수정
        eventDetails.put("timestamp", System.currentTimeMillis());

        try {
            sseEmitterService.notifyToPoliceTest(id, eventDetails);
            log.info("Notification sent successfully to ID: {}", id);
            return ResponseEntity.ok("Notification sent to ID: " + id);
        } catch (Exception e) {
            log.error("Error sending notification to ID: {}", id, e);
            return ResponseEntity.status(500).body("Error sending notification to ID: " + id);
        }
    }
}
