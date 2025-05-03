package com.team109.javara.domain.vehicle.controller;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.vehicle.dto.ArrestStatusDto;
import com.team109.javara.domain.vehicle.dto.DetectionResponseDto;
import com.team109.javara.domain.vehicle.dto.WantedVehicleRequestDto;
import com.team109.javara.domain.vehicle.dto.WantedVehicleResponseDto;
import com.team109.javara.domain.vehicle.service.WantedVehicleService;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import com.team109.javara.global.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/wanted-vehicles")
public class WantedVehicleController {
    private final MemberRepository memberRepository;
    private final WantedVehicleService wantedVehicleService;
    private final MemberService memberService;

    @Operation(summary = "수배차량 전체 조회", description = "모든 수배차량 정보를 조회합니다.")
    @GetMapping
    public BaseResponse<List<WantedVehicleResponseDto>> getAllWantedVehicles(@AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 확인
        memberService.verifyCurrentMember(userDetails);
        //끝

        List<WantedVehicleResponseDto> vehicles = wantedVehicleService.getAllWantedVehicles();
        return BaseResponse.success("수배차량 조회 성공", vehicles);
    }

    @Operation(summary = "수배차량 조회", description = "수배차량 정보를 조회합니다.")
    @GetMapping("/{wanted-vehicle}")
    public BaseResponse<WantedVehicleResponseDto> getWantedVehicles(@PathVariable("wanted-vehicle") String wantedVehicleNumber, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 확인
        memberService.verifyCurrentMember(userDetails);
        //끝

        WantedVehicleResponseDto vehicle = wantedVehicleService.getWantedVehicle(wantedVehicleNumber);
        return BaseResponse.success("수배차량 조회 성공", vehicle);
    }

    @Operation(summary = "수배차량 등록", description = "새로운 수배차량을 등록합니다.")
    @PostMapping
    public BaseResponse<WantedVehicleResponseDto> registerWantedVehicle(@Valid @RequestBody WantedVehicleRequestDto requestDto, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 확인
        memberService.verifyCurrentMember(userDetails);
        //끝

        WantedVehicleResponseDto response = wantedVehicleService.registerWantedVehicle(requestDto);
        return BaseResponse.success("수배차량 등록 성공", response);
    }

    @Operation(summary = "수배차량 검거 완료 여부 설정", description = "수배 완료 여부설정.")
    @PostMapping("/arrest")
    public BaseResponse<Object> updateArrestStatus(@Valid @RequestBody ArrestStatusDto requestDto, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMember(userDetails);
        //끝

        wantedVehicleService.updateArrestStatus(requestDto);

        return BaseResponse.success("수배차량 검거 완료 여부 설정 변경 성공");
    }


    @Operation(summary = "내가 발견한 수배차량 목록 조회", description = "내가 발견한 수배차량 목록 조회합니다.")
    @GetMapping("/detections")
    public BaseResponse<List<DetectionResponseDto>> getDetections(@AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        Member member = memberService.getCurrentMember(userDetails);
        //끝

        List<DetectionResponseDto> vehicle = wantedVehicleService.getDetection(member.getReporterName(), member.getRole());
        return BaseResponse.success("수배차량 조회 성공", vehicle);
    }
}
