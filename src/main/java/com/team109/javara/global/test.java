package com.team109.javara.global;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.domain.webSocket.service.WebSocketService;
import com.team109.javara.global.common.response.BaseResponse;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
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
@RequestMapping("/test")
public class test {
    private final MemberService memberService;
    private final MemberRepository memberRepository;
    private final WebSocketService webSocketService;

    @Operation(summary = "유저 아이디 기반으로 어드민 만들기", description = "어드민 만들기")
    @GetMapping(value = "{username}")
    public BaseResponse makeAdmin(@PathVariable String username) {
        Member member = memberRepository.findByUsername(username).orElseThrow(()-> new GlobalException(ErrorCode.MEMBER_NOT_FOUND));
                member.setAdmin(Role.ADMIN);
                memberRepository.save(member);
        return BaseResponse.success("유저를 어드민으로 만들기 성공");
    }

    @Operation(summary = "로그인 필요한 사이트 get 요청 테스트", description = "로그인 필요한 사이트 get 요청 테스트")
    @GetMapping(value = "/test/{status}")
    @Transactional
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

        try{
            log.info("id {} memberStatus {} ", member.getId(), memberStatus);
            //memberService.updatePoliceStatus(member.getId(), memberStatus);
            log.info(" memberService.updatePoliceStatus");
            webSocketService.updateMemberStatus(member.getId(), memberStatus);
            log.info(" webSocketService.updatePoliceStatus");
        }catch (NullPointerException e){
            throw new GlobalException(ErrorCode.DEVICE_NOT_FOUND);
        }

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


        webSocketService.updateDeviceId(member.getId(), deviceId);

        //memberService.updateEdgeDeviceId(member.getId(), deviceId);
        return BaseResponse.success("잘바꿈", deviceId);
    }

}
