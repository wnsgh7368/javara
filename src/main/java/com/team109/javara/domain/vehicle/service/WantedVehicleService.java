package com.team109.javara.domain.vehicle.service;

import com.team109.javara.domain.member.entity.Member;
import com.team109.javara.domain.member.entity.enums.Role;
import com.team109.javara.domain.task.service.TaskService;
import com.team109.javara.domain.vehicle.dto.ArrestStatusDto;
import com.team109.javara.domain.vehicle.dto.DetectionResponseDto;
import com.team109.javara.domain.vehicle.dto.WantedVehicleRequestDto;
import com.team109.javara.domain.vehicle.dto.WantedVehicleResponseDto;
import com.team109.javara.domain.vehicle.entity.WantedVehicle;
import com.team109.javara.domain.vehicle.entity.enums.WantedVehicleStatus;
import com.team109.javara.domain.vehicle.repository.WantedVehicleRepository;
import com.team109.javara.global.common.exception.ErrorCode;
import com.team109.javara.global.common.exception.GlobalException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WantedVehicleService {
    //TODO: 임무에 memberId 등록해야함!!!!!!!!!

    private final WantedVehicleRepository wantedVehicleRepository;
    private final TaskService taskService;

    public List<WantedVehicleResponseDto> getAllWantedVehicles() {
        List<WantedVehicle> wantedVehicles = wantedVehicleRepository.findAllByOrderByCreatedAtDesc();
        return wantedVehicles.stream()
                .map(WantedVehicleResponseDto::fromEntity)
                .collect(Collectors.toList());
    }

    public WantedVehicleResponseDto getWantedVehicle(String wantedVehicleNumber) {
        WantedVehicle wantedVehicle = wantedVehicleRepository.findByWantedVehicleNumber(wantedVehicleNumber)
                .orElseThrow(() -> new GlobalException(ErrorCode.VEHICLE_NOT_FOUND));

        return WantedVehicleResponseDto.fromEntity(wantedVehicle);
    }

    @Transactional
    public WantedVehicleResponseDto registerWantedVehicle(WantedVehicleRequestDto requestDto) {
        WantedVehicle wantedVehicle = new WantedVehicle();

        wantedVehicle.setWantedVehicleNumber(requestDto.getWantedVehicleNumber());
        wantedVehicle.setCaseNumber(requestDto.getCaseNumber());
        wantedVehicle.setCrimeType(requestDto.getCrimeType());
        wantedVehicle.setOwnerName(requestDto.getOwnerName());
        wantedVehicle.setNotes(requestDto.getNotes());
        wantedVehicle.setWantedVehicleStatus(WantedVehicleStatus.WANTED); // 차량 상태 추가

        WantedVehicle savedVehicle = wantedVehicleRepository.save(wantedVehicle);

        // 새로운 임무 생성
        taskService.createTask(savedVehicle);

        return WantedVehicleResponseDto.fromEntity(savedVehicle);
    }

    @Transactional
    public void updateArrestStatus(ArrestStatusDto requestDto) {
        //차량 정보 가져오기
        WantedVehicle wantedVehicle = wantedVehicleRepository.findByWantedVehicleNumber(requestDto.getWantedVehicleNumber())
                .orElseThrow(() -> new GlobalException(ErrorCode.VEHICLE_NOT_FOUND));


        if (requestDto.getWantedVehicleStatus() == WantedVehicleStatus.CAPTURED) {
            taskService.taskCompleted(wantedVehicle);
        }
        wantedVehicle.setWantedVehicleStatus(requestDto.getWantedVehicleStatus()); // 차량 상태 추가

    }

    public List<DetectionResponseDto> getDetection(String reporterName, Role role) {
        // meberid에 해당하면서 잡힌 목록 보여중
        List<WantedVehicle> vehicles;


        //경찰일 경우에 모든 정보 줌
        if (role == Role.POLICE) {
            vehicles = wantedVehicleRepository.findByLocations_ReporterName(reporterName);
            log.debug("경찰일경우 전체 줌");
            return vehicles.stream()
                    .map(DetectionResponseDto::fromEntityToPolice)
                    .collect(Collectors.toList());
        } else {
            // 일반 사용자일 경우 전체 수배 차량 조회
            vehicles = wantedVehicleRepository.findByLocations_ReporterName(reporterName);
            log.debug("사용자일경우 일부만 줌");
            return vehicles.stream()
                    .map(DetectionResponseDto::fromEntityToUser)
                    .collect(Collectors.toList());
        }
    }


}