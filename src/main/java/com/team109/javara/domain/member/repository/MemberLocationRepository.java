package com.team109.javara.domain.member.repository;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.PoliceLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MemberLocationRepository extends JpaRepository<PoliceLocation, Long> {
    // 특정 멤버의 모든 위치 기록을 생성 시간 내림차순으로 조회
    List<PoliceLocation> findByMemberIdOrderByCreatedAtDesc(Member member);

    // 특정 멤버의 가장 최신 위치 기록 하나만 조회 (JPA 쿼리 메서드 키워드 활용)
    Optional<PoliceLocation> findTopByMemberIdOrderByCreatedAtDesc(Member member);
}
