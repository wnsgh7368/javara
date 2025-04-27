package com.team109.javara.domain.member.service;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.MemberStatus;
import com.team109.javara.domain.member.repository.MemberRepository;
import com.team109.javara.domain.mqtt.service.MqttService;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
public class MemberService {
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private MqttService mqttService;

    @Transactional
    public void updatePoliceStatus(Long memberId, MemberStatus newStatus) {
        log.info("Attempting to update status for member [{}] to [{}].", memberId, newStatus);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND, "사용자 못찾음 id: " + memberId));

        // 상태 변경이 없으면 종료
        if (member.getMemberStatus() == newStatus) {
            log.info("Member [{}] already has status [{}]. No update needed.", memberId, newStatus);
            return;
        }

        MemberStatus oldStatus = member.getMemberStatus(); //로그 저장용
        member.setMemberStatus(newStatus);

        // DB 업데이트
        memberRepository.save(member);
        log.info("Update member [{}] status [{}] to [{}] in DB.", memberId, oldStatus, newStatus);


        // 새 상태에 따른 MQTT 명령 페이로드 생성
        mqttService.mqttUpdatePoliceStatus(member);
    }


    @Transactional
    public void updateEdgeDeviceId(Long memberId, String newEdgeDeviceId) {
        log.info("member [{}]의 엣지디바이스 id 변경 {}", memberId, newEdgeDeviceId);

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new GlobalException(ErrorCode.MEMBER_NOT_FOUND, "사용자 못찾음 id: " + memberId));

        // 상태 변경이 없으면 종료
        if (member.getEdgeDeviceId() == newEdgeDeviceId) {
            log.info("Member의 [{}] edgeDeviceId 같음 [{}]. No update needed.", memberId, newEdgeDeviceId);
            return;
        }


        // 1. DB 상태 업데이트
        member.setEdgeDeviceId(newEdgeDeviceId);
        memberRepository.save(member);
        log.info("Updated member [{}] EdgeDeviceId[{}] in DB.", memberId, newEdgeDeviceId);


        // 새 상태에 따른 MQTT 명령 페이로드 생성
        mqttService.mqttUpdateEdgeDeviceId(member);

    }
}