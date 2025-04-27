package com.team109.javara.global.common.exception;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 인증/인가 관련 (401 Unauthorized, 403 Forbidden)
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "AUTH_001", "유효하지 않은 리프레시 토큰입니다."),
    TOKEN_MISMATCH(HttpStatus.UNAUTHORIZED, "AUTH_002", "리프레시 토큰이 일치하지 않습니다."),
    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED, "AUTH_003", "인증에 실패했습니다."),
    AUTHORIZATION_FAILED(HttpStatus.FORBIDDEN, "AUTH_004", "접근 권한이 없습니다."),

    // 사용자/리소스 관련 (404 Not Found, 409 Conflict, 400 Bad Request)
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "USER_001", "해당 사용자를 찾을 수 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "RES_001", "요청한 리소스를 찾을 수 없습니다."),
    DUPLICATE_USERNAME(HttpStatus.CONFLICT, "USER_002", "이미 사용 중인 아이디입니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "COMMON_001", "입력 값이 올바르지 않습니다."),
    WANTED_VEHICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "VEHICLE_001", "해당 수배차량이 없습니다."),


    // 서버 내부 오류 (500 Internal Server Error)
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "SERVER_001", "서버 내부 오류가 발생했습니다.");

    // 필요한 다른 오류 코드 추가...

    private final HttpStatus status;
    private final String code; // 필요시 고유 에러 코드 문자열 추가
    private final String message; // 기본 에러 메시지
}