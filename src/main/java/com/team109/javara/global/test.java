package com.team109.javara.global;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.member.service.MemberService;
import com.team109.javara.global.common.base.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/test")
public class test {
    private final MemberService memberService;
    private final MemberRepository memberRepository;

    @Operation(summary = "로그인 필요한 사이트 get 요청 테스트", description = "로그인 필요한 사이트 get 요청 테스트")
    @GetMapping(value = "/test/{status}")
    public BaseResponse<MemberStatus> test1(@PathVariable String status) {
        MemberStatus memberStatus = MemberStatus.valueOf(status.toUpperCase());
        memberService.updatePoliceStatus(1L, memberStatus);

        return BaseResponse.success("토큰테스트성공", memberStatus);
    }

    @GetMapping("/test/get")
    public BaseResponse<MemberStatus> getTest() {
        Member member = memberRepository.findById(1L).orElseThrow();

        return BaseResponse.success("맴버상태", member.getMemberStatus());
    }

    @PostMapping(value = "/device/{deviceId}")
    public BaseResponse<Object> changeDeviceId(@PathVariable String deviceId) {
        memberService.updateEdgeDeviceId(1L, deviceId);
        return BaseResponse.success("잘바꿈", deviceId);
    }

}
