package com.team109.javara.domain.vehicle.controller;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.vehicle.dto.ArrestStatusDto;
import com.team109.javara.domain.vehicle.dto.DetectionResponseDto;
import com.team109.javara.domain.vehicle.dto.AppWantedVehicleRequestDto;
import com.team109.javara.domain.vehicle.dto.AppWantedVehicleResponseDto;
import com.team109.javara.domain.vehicle.service.AppWantedVehicleService;
import com.team109.javara.global.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/app/wanted-vehicles")
public class AppWantedVehicleController {
    private final MemberRepository memberRepository;
    private final AppWantedVehicleService appWantedVehicleService;
    private final MemberService memberService;

    @Operation(summary = "수배차량 전체 조회", description = "모든 수배차량 정보를 조회합니다.")
    @GetMapping
    public BaseResponse<List<AppWantedVehicleResponseDto>> getAllWantedVehicles(@AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 확인
        memberService.verifyCurrentMember(userDetails);
        //끝

        List<AppWantedVehicleResponseDto> vehicles = appWantedVehicleService.getAllWantedVehicles();
        return BaseResponse.success("수배차량 조회 성공", vehicles);
    }

    @Operation(summary = "수배차량 조회", description = "수배차량 정보를 조회합니다.")
    @GetMapping("/{wanted-vehicle}")
    public BaseResponse<AppWantedVehicleResponseDto> getWantedVehicles(@PathVariable("wanted-vehicle") String wantedVehicleNumber, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 확인
        memberService.verifyCurrentMember(userDetails);
        //끝

        AppWantedVehicleResponseDto vehicle = appWantedVehicleService.getWantedVehicle(wantedVehicleNumber);
        return BaseResponse.success("수배차량 조회 성공", vehicle);
    }

//    @Operation(summary = "수배차량 등록", description = "새로운 수배차량을 등록합니다.")
//    @PostMapping
//    public BaseResponse<AppWantedVehicleResponseDto> registerWantedVehicle(@Valid @RequestBody AppWantedVehicleRequestDto requestDto, @AuthenticationPrincipal UserDetails userDetails) {
//        //로그인 정보로  member 확인
//        memberService.verifyCurrentMember(userDetails);
//        //끝
//
//        AppWantedVehicleResponseDto response = appWantedVehicleService.registerWantedVehicle(requestDto);
//        return BaseResponse.success("수배차량 등록 성공", response);
//    }

    @Operation(summary = "수배차량 검거 완료 여부 설정", description = "수배 완료 여부설정.")
    @PostMapping("/arrest")
    public BaseResponse<Object> updateArrestStatus(@Valid @RequestBody ArrestStatusDto requestDto, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMember(userDetails);
        //끝

        appWantedVehicleService.updateArrestStatus(requestDto);

        return BaseResponse.success("수배차량 검거 완료 여부 설정 변경 성공");
    }


    @Operation(summary = "내가 발견한 수배차량 목록 조회", description = "내가 발견한 수배차량 목록 조회합니다.")
    @GetMapping("/detections")
    public BaseResponse<List<DetectionResponseDto>> getDetections(@AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMember(userDetails);
        //끝

        List<DetectionResponseDto> vehicle = appWantedVehicleService.getDetection(member.getReporterName(), member.getRole());
        return BaseResponse.success("수배차량 조회 성공", vehicle);
    }
}
