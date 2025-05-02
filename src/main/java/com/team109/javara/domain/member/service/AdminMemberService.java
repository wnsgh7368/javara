package com.team109.javara.domain.member.service;

import com.team109.javara.domain.member.dto.MemberInfoResponseDto;
import com.team109.javara.domain.member.dto.MemberRequestDto;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

public interface AdminMemberService {
    MemberInfoResponseDto createMember(MemberRequestDto requestDto);
    List<MemberInfoResponseDto> getAllMembers();
    MemberInfoResponseDto getMemberById(Long memberId);
    MemberInfoResponseDto updateMember(Long memberId, MemberRequestDto requestDto);
    void deleteMember(Long memberId);
}
