package com.team109.javara.global.sse.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import com.team109.javara.domain.tracking.dto.TrackingDecisionResponseDto;


@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final SseEmitterService sseEmitterService;


    public void notifyForTaskDecision(Long memberId, String wantedVehicleNumber ,Long taskId){
        TrackingDecisionResponseDto responseDto = new TrackingDecisionResponseDto();

        responseDto.setMemberId(memberId);
        responseDto.setWantedVehicleNumber(wantedVehicleNumber);
        responseDto.setTaskId(taskId);

        log.info("Attempting to send notification to ID: {}", memberId);
        try {
            String eventName = "decision-alert";
            sseEmitterService.sendEventToPolice(memberId, eventName, responseDto);

            log.info("Successfully sent event '{}' to ID: {} data: [{}]", eventName, memberId, responseDto);

        } catch (Exception e) {
            log.error("Failed to send event via SseEmitterService for ID={}: {}", memberId, e.getMessage());

        }
    }

}
