package com.team109.javara.global;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.webSocket.service.WSTestService;
import com.team109.javara.global.common.response.BaseResponse;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/test")
public class test {
    private final MemberService memberService;
    private final MemberRepository memberRepository;
    private final WSTestService wsTestService;

    @Operation(summary = "로그인 필요한 사이트 get 요청 테스트", description = "로그인 필요한 사이트 get 요청 테스트")
    @GetMapping(value = "/test/{status}")
    public BaseResponse<MemberStatus> test1(@PathVariable String status, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        if (userDetails == null) {
            throw new GlobalException(ErrorCode.AUTHENTICATION_FAILED);
        }
        Member member = memberRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
        //끝

        MemberStatus memberStatus;
        try {
            memberStatus = MemberStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new GlobalException(ErrorCode.INVALID_INPUT_VALUE, "Invalid status value");
        }


        log.info("id {} memberStatus {} ", member.getId(), memberStatus);
        memberService.updatePoliceStatus(member.getId(), memberStatus);
        log.info(" memberService.updatePoliceStatus");
        wsTestService.updateMemberStatus(member.getId(), memberStatus);
        log.info(" wsTestService.updatePoliceStatus");
        return BaseResponse.success("토큰테스트성공", memberStatus);
    }

    @GetMapping("/test/get")
    public BaseResponse<MemberStatus> getTest() {
        Member member = memberRepository.findById(1L).orElseThrow();

        return BaseResponse.success("상태 변경 성공", member.getMemberStatus());
    }

    @PostMapping(value = "/device/{deviceId}")
    public BaseResponse<Object> changeDeviceId(@PathVariable String deviceId, @AuthenticationPrincipal UserDetails userDetails) {
        //로그인 정보로  member 가져옴
        if (userDetails == null) {
            throw new GlobalException(ErrorCode.AUTHENTICATION_FAILED);
        }
        Member member = memberRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
        //끝


        wsTestService.updateDeviceId(member.getId(), deviceId);

        memberService.updateEdgeDeviceId(member.getId(), deviceId);
        return BaseResponse.success("잘바꿈", deviceId);
    }

}
