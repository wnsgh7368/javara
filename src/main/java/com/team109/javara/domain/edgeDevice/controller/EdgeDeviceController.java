package com.team109.javara.domain.edgeDevice.controller;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import com.team109.javara.global.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/edge-devices")
public class EdgeDeviceController {
    private final MemberRepository memberRepository;
    private final MemberService memberService;

    // edgeDevice <-> server
    //TODO 검증 밑, 내장 db 업데이트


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
