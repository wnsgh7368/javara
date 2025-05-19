package com.team109.javara.global;

import com.team109.javara.domain.image.dto.ImageResponse;
import com.team109.javara.domain.image.entity.Image;
import com.team109.javara.domain.image.service.ImageService;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.task.entity.Task;
import com.team109.javara.domain.task.entity.enums.TaskStatus;
import com.team109.javara.domain.task.repository.TaskRepository;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
import com.team109.javara.domain.webSocket.service.WebSocketService;
import com.team109.javara.global.common.response.BaseResponse;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import com.team109.javara.global.sse.service.NotificationService;
import com.team109.javara.global.sse.service.SseEmitterService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/test")
public class test {
    private final MemberRepository memberRepository;
    private final WebSocketService webSocketService;
    private final SseEmitterService sseEmitterService;
    private final WantedVehicleRepository wantedVehicleRepository;
    private final ImageService imageService;
    private final NotificationService notificationService;
    private final TaskRepository taskRepository;

        @Autowired
        private DataSource dataSource;

        @DeleteMapping("/drop-column")
        public ResponseEntity<String> dropColumn() {
            String sql = "ALTER TABLE police_location DROP COLUMN member";

            try (Connection conn = dataSource.getConnection();
                 Statement stmt = conn.createStatement()) {

                stmt.executeUpdate(sql);
                return ResponseEntity.ok("Column dropped successfully.");
            } catch (SQLException e) {
                e.printStackTrace();
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Failed to drop column: " + e.getMessage());
            }
        }


    @Operation(summary = "이미지 업로드 테스트")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImageResponse> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "memberId", required = false) Long memberId,
            @RequestParam("wantedVehicleId") Long wantedVehicleId) {

        try {
            Member member = null;
            if (memberId != null) {
                member = memberRepository.findById(memberId)
                        .orElseThrow(() -> new RuntimeException("Member not found with id: " + memberId));
            }

            WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId)
                    .orElseThrow(() -> new RuntimeException("WantedVehicle not found with id: " + wantedVehicleId));

            Image savedImage = imageService.storeImage(file, member, wantedVehicle);

            ImageResponse response = new ImageResponse(
                    savedImage.getImageId(),
                    savedImage.getImageUrl()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ImageResponse(null, null));
        }
    }
    @Operation(summary = "특정 패널티 내리기")
    @PostMapping(value = "/reducePenalty")
    public void reducePenalty(@RequestParam Long memberId){
            Member member = memberRepository.findById(memberId).orElseThrow(()-> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
            if (member != null) {
                log.info("특정 패널티 내리기");
                member.reducePenalty(member);
                memberRepository.save(member);
            }
            log.info("맴버 패널티 {}",member.getPenaltyPoints());



    }
    @Operation(summary = "sse로 메시지 보내기 테스트 컨트롤러")
    @PostMapping(value = "/sse/send")
    public void sendSse(@RequestParam Long memberId,
                                              @RequestParam String wantedVehicleNumber,
                                              @RequestParam Long taskId){

        notificationService.notifyForTaskDecision(memberId, wantedVehicleNumber ,taskId);


    }
    @Transactional
    @Operation(summary = "특정 task assigned 로 바꾸기")
    @PostMapping(value = "/task/assigned")
    public void changeTask(@RequestParam Long memberId,
            @RequestParam Long wantedVehicleId,
                        @RequestParam Long taskId){
            Task task = taskRepository.findById(taskId).orElseThrow();
            task.setTaskStatus(TaskStatus.ASSIGNED);
            WantedVehicle wantedVehicle = wantedVehicleRepository.findById(wantedVehicleId).orElseThrow();
            wantedVehicle.setWantedVehicleStatus(WantedVehicleStatus.TRACKING);
            taskRepository.save(task);
            wantedVehicleRepository.save(wantedVehicle);

        notificationService.notifyForTaskDecision(memberId, wantedVehicle.getWantedVehicleNumber(), task.getTaskId());
        log.info("Task [{}] 상태 [ASSIGNED], 경찰한테 알림 보내기 성공 member [{}]", task.getTaskId(), memberId);

    }
    @Operation(summary = "특정 task assigned 로 바꾸기")
    @PostMapping(value = "/task/changemember")
    public void changeTaskMember(@RequestParam Long memberId,
                           @RequestParam Long taskId){
        Task task = taskRepository.findById(taskId).orElseThrow();
        task.setAssignedMember(memberRepository.findById(memberId).orElseThrow());
        taskRepository.save(task);

        log.info("Task 변경 성공 member [{}]", memberId);

    }


    @Operation(summary = "이건 작동 안함 이거 사용")
    @GetMapping(value = "/sse/connect/{id}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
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


    @Operation(summary = "유저 아이디 기반으로 어드민 만들기", description = "어드민 만들기")
    @GetMapping(value = "{username}")
    public BaseResponse makeAdmin(@PathVariable String username) {
        Member member = memberRepository.findByUsername(username).orElseThrow(()-> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
                member.setAdmin(Role.ADMIN);
                memberRepository.save(member);
        return BaseResponse.success("유저를 어드민으로 만들기 성공");
    }



    @GetMapping("/test/get")
    public BaseResponse<MemberStatus> getTest() {
        Member member = memberRepository.findById(1L).orElseThrow();

        return BaseResponse.success("상태 변경 성공", member.getMemberStatus());
    }



}
