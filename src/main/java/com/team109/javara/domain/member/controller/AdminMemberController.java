package com.team109.javara.domain.member.controller;

import com.team109.javara.domain.member.dto.MemberRequestDto;
import com.team109.javara.domain.member.dto.MemberInfoResponseDto;
import com.team109.javara.domain.member.service.AdminMemberService;
import com.team109.javara.global.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final AdminMemberService adminMemberService;

    @PostMapping
    public ResponseEntity<ApiResponse<MemberInfoResponseDto>> createMember(@RequestBody MemberRequestDto requestDto) {
        MemberInfoResponseDto response = adminMemberService.createMember(requestDto);
        return ResponseEntity.ok(ApiResponse.success("회원 등록 성공", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<MemberInfoResponseDto>>> getAllMembers() {
        List<MemberInfoResponseDto> members = adminMemberService.getAllMembers();
        return ResponseEntity.ok(ApiResponse.success("전체 회원 조회 성공", members));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<MemberInfoResponseDto>> getMemberById(@PathVariable Long id) {
        MemberInfoResponseDto response = adminMemberService.getMemberById(id);
        return ResponseEntity.ok(ApiResponse.success("회원 조회 성공", response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MemberInfoResponseDto>> updateMember(
            @PathVariable Long id,
            @RequestBody MemberRequestDto requestDto) {
        MemberInfoResponseDto response = adminMemberService.updateMember(id, requestDto);
        return ResponseEntity.ok(ApiResponse.success("회원 수정 성공", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMember(@PathVariable Long id) {
        adminMemberService.deleteMember(id);
        return ResponseEntity.ok(ApiResponse.success("회원 삭제 성공", null));
    }
}
