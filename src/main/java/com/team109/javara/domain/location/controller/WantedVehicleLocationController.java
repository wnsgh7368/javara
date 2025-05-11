package com.team109.javara.domain.location.controller;

import com.team109.javara.domain.location.dto.WantedVehicleLocationResponseDto;
import com.team109.javara.domain.location.service.WantedVehicleLocationService;
import com.team109.javara.global.common.response.BaseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/map")
@RequiredArgsConstructor
public class WantedVehicleLocationController {
    private final WantedVehicleLocationService locationService;

    @GetMapping("/wanted-vehicle")
    public BaseResponse<List<WantedVehicleLocationResponseDto>> getWantedVehiclesInViewport(
            @RequestParam double centerLat,
            @RequestParam double centerLng,
            @RequestParam int zoomLevel
    ) {
        List<WantedVehicleLocationResponseDto> result = locationService.findVehiclesInViewport(centerLat, centerLng, zoomLevel);
        return BaseResponse.success("조회성공", result);
    }


}
