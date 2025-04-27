package com.team109.javara.domain.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class TokenResponseDto {
    //private String type = "Bearer";
    private String username; //로그인한 policeId 매밍되서 바꿔야함
    private String accessToken;
    private String refreshToken;
}