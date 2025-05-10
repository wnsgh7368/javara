package com.team109.javara.domain.edgeDevice.controller;

import com.team109.javara.domain.edgeDevice.dto.VerificationResponseDto;
import com.team109.javara.domain.image.dto.ImageResponse;
import com.team109.javara.domain.image.entity.Image;
import com.team109.javara.domain.image.service.ImageService;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.tracking.service.TrackingDecisionService;
import com.team109.javara.domain.vehicle.dto.EdgeDeviceWantedVehicleResponseDto;
import com.team109.javara.domain.vehicle.dto.WantedVehicleResponseDto;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import com.team109.javara.global.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/edge-devices")
public class EdgeDeviceController {
    private final MemberRepository memberRepository;
    private final MemberService memberService;
    private final ImageService imageService;
    private final WantedVehicleRepository wantedVehicleRepository;
    private final TrackingDecisionService trackingDecisionService;
    // edgeDevice <-> server
    //TODO 검증 밑, 내장 db 업데이트
    @Operation(summary = "[엣지디바이스 전용] 수배차량 검증")
    @PostMapping(value = "/verification")
    public BaseResponse<VerificationResponseDto> verify(@RequestParam("file") MultipartFile file,
                                                        @RequestParam(value = "deviceId", required = true) String deviceId,
                                                        @RequestParam(value = "wantedVehicleNumber", required = true) String wantedVehicleNumber
    ){
        Member member = memberRepository.findByEdgeDeviceId(deviceId).orElseThrow(()-> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
        WantedVehicle wantedVehicle = wantedVehicleRepository.findByWantedVehicleNumber(wantedVehicleNumber).orElseThrow(()-> new GlobalException(ErrorCode.VEHICLE_NOT_FOUND));
        if(wantedVehicle.getWantedVehicleStatus() != WantedVehicleStatus.WANTED){
            return BaseResponse.fail("수배중이 아닙니다", HttpStatus.CONFLICT);
        }
        //TODO 이걸 void로 할까??
        Image savedImage = imageService.storeImage(file, member, wantedVehicle);
        log.info("엣지디바이스 [{}]에서 보내온 이미지 저장 성공",deviceId);

        VerificationResponseDto responseDto = new VerificationResponseDto();
        responseDto.setWantedVehicleNumber(wantedVehicle.getWantedVehicleNumber());
        responseDto.setWantedVehicleStatus(wantedVehicle.getWantedVehicleStatus());

        //경찰일경우 알림 보내야함
        if(member.getRole() == Role.POLICE){
            try {
                trackingDecisionService.initiateFirstTaskDecision(member.getEdgeDeviceId(), wantedVehicle.getWantedVehicleNumber());
                log.info("initiateFirstTaskDecision 처리 완료");
            }catch (Exception e){
                return BaseResponse.fail("Task 상태가 ACTIVE 일떄만 가능합니다.", HttpStatus.BAD_REQUEST);
            }
        }

        return BaseResponse.success("수배차량입니다", responseDto);
    }

    @Operation(summary = "[엣지디바이스 전용] 수배차량목록 가져오기")
    @GetMapping("/WantedVehicleList")
    public BaseResponse<List<EdgeDeviceWantedVehicleResponseDto>> getWantedVehicleList(){
        List<EdgeDeviceWantedVehicleResponseDto> responses =wantedVehicleRepository.findAll().stream()
                .map(EdgeDeviceWantedVehicleResponseDto::fromEntity)
                .collect(Collectors.toList());
        return BaseResponse.success("전체 수배 차량 조회 성공", responses);
    }


    @Operation(summary = "이미지 업로드 테스트 삭제예정")
    @PostMapping("/upload")
    public ResponseEntity<ImageResponse> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "memberId", required = false) Long memberId, // memberId는 선택적일 수 있음
            @RequestParam("wantedVehicleId") Long wantedVehicleId) { // wantedVehicleId는 필수라고 가정

        try {
            // memberId나 wantedVehicleId를 사용하여 실제 Member, WantedVehicle 엔티티를 조회
            // 실제로는 ID만 넘기는 것보다, 인증된 사용자 정보를 활용하거나 다른 DTO로 받을 수 있음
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
                    savedImage.getImageUrl() // 프론트에서 사용할 URL
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            // 간단한 예외 처리, 실제로는 더 상세한 예외 처리 필요
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ImageResponse(null, null));
        }
    }


    // app <-> server
    @Operation(summary = "경찰 순찰모드", description = "경찰 순찰모드입니다.")
    @PostMapping(value = "/app/police/{status}")
    public BaseResponse<MemberStatus> patrolMode(@PathVariable String status, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMemberPolice(userDetails);
        //끝

        // status 대문자로 바꿔줌
        MemberStatus memberStatus = MemberStatus.from(status);


        try{
            log.info("id {} memberStatus {} ", member.getId(), memberStatus);
            memberService.updateMemberStatus(member, memberStatus);
            log.info(" wsTestService.updatePoliceStatus");
        }catch (NullPointerException e){
            throw new GlobalException(ErrorCode.DEVICE_NOT_FOUND);
        }

        return BaseResponse.success("순찰모드 변경을 성공했습니다", memberStatus);
    }

    @Operation(summary = "일반 시민 주행모드", description = "일반 시민 주행모드입니다.")
    @PostMapping(value = "/app/user/{status}")
    public BaseResponse<MemberStatus> driveMode(@PathVariable String status, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMember(userDetails);
        //끝

        // status 대문자로 바꿔줌
        MemberStatus memberStatus = MemberStatus.from(status);


        try{
            log.info("id {} memberStatus {} ", member.getId(), memberStatus);
            memberService.updateMemberStatus(member, memberStatus);
            log.info(" wsTestService.updatePoliceStatus");
        }catch (NullPointerException e){
            throw new GlobalException(ErrorCode.DEVICE_NOT_FOUND);
        }

        return BaseResponse.success("주행모드 변경을 성공했습니다.", memberStatus);
    }

}