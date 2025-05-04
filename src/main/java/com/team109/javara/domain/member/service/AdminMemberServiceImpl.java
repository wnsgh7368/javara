package com.team109.javara.domain.member.service;

import com.team109.javara.domain.member.dto.MemberRequestDto;
import com.team109.javara.domain.member.dto.MemberInfoResponseDto;
import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.Gender;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminMemberServiceImpl implements AdminMemberService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    // Create
    @Override
    public MemberInfoResponseDto createMember(MemberRequestDto requestDto) {
        Member member = Member.builder()
                .username(requestDto.getUsername())
                .password(passwordEncoder.encode(requestDto.getPassword()))
                .name(requestDto.getName())
                .gender(Gender.valueOf(requestDto.getGender()))
                .role(Role.valueOf(requestDto.getRole()))
                .policeId(requestDto.getPoliceId())
                .edgeDeviceId(requestDto.getEdgeDeviceId())
                .build();

        return MemberInfoResponseDto.fromEntity(memberRepository.save(member));
    }

    // Read All
    @Override
    public List<MemberInfoResponseDto> getAllMembers() {
        return memberRepository.findAll().stream()
                .map(MemberInfoResponseDto::fromEntity)
                .collect(Collectors.toList());
    }

    // Read by ID
    @Override
    public MemberInfoResponseDto getMemberById(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        return MemberInfoResponseDto.fromEntity(member);
    }

    // Update
    @Override
    public MemberInfoResponseDto updateMember(Long memberId, MemberRequestDto requestDto) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        member.changePassword(passwordEncoder.encode(requestDto.getPassword()));
        member.setMemberStatus(member.getMemberStatus()); // 필요하면 수정
        member.changeRole(Role.valueOf(requestDto.getRole()));
        member.setEdgeDeviceId(requestDto.getEdgeDeviceId());
        // 기타 필요 필드 추가 수정

        return MemberInfoResponseDto.fromEntity(memberRepository.save(member));
    }

    // Delete by ID
    @Override
    public void deleteMember(Long memberId) {
        memberRepository.deleteById(memberId);
    }
}
