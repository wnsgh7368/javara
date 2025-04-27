package com.team109.javara.domain.member.repository;

import com.team109.javara.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findById(Long id);

    Optional<Member> findByUsername(String username);

    Optional<Member> findByEdgeDeviceId(String edgeDeviceId);

    boolean existsByPoliceId(String username);

    boolean existsByUsername(String username);
}
