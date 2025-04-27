package com.team109.javara.domain.member.repository;

import com.team109.javara.domain.member.entity.PoliceList;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PoliceListRepository extends JpaRepository<PoliceList, Long> {
    boolean existsByPoliceUniqueId(String PoliceUniqueId);
}