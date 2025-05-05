package com.team109.javara.global.common.exception;


import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 인증/인가 관련 (401 Unauthorized, 403 Forbidden)
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED,  "유효하지 않은 리프레시 토큰입니다."),
    TOKEN_MISMATCH(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 일치하지 않습니다."),
    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED,  "인증에 실패했습니다."),
    AUTHORIZATION_FAILED(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),

    // 사용자/리소스 관련 (404 Not Found, 409 Conflict, 400 Bad Request)
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND,  "해당 사용자를 찾을 수 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND,  "요청한 리소스를 찾을 수 없습니다."),
    DUPLICATE_USERNAME(HttpStatus.CONFLICT,  "이미 사용 중인 아이디입니다."),
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST,  "입력 값이 올바르지 않습니다."),
    WANTED_VEHICLE_NOT_FOUND(HttpStatus.NOT_FOUND,  "해당 수배차량이 없습니다."),
    PASSWORD_NOT_MATCH(HttpStatus.BAD_REQUEST, "현재 비밀번호가 일치하지 않습니다."),
    DUPLICATE_PASSWORD(HttpStatus.BAD_REQUEST, "비밀번호가 같습니다."),
    DUPLICATE_STATUS(HttpStatus.BAD_REQUEST, "상태가 같습니다."),
    DUPLICATE_EDGE_DEVICE_ID(HttpStatus.BAD_REQUEST, "엣지디바이스id가 같습니다."),
    //엣지디바이스 관련
    DEVICE_NOT_FOUND(HttpStatus.NOT_FOUND,  "엣지디바이스가 없습니다."),


    //수배차량 관련
    VEHICLE_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 수배차량이 없습니다."),
    DUPLICATE_CASE_NUMBER(HttpStatus.CONFLICT, "이미 존재하는 사건 번호입니다."),

    //임무 관련
    TASK_NOT_FOUND(HttpStatus.NOT_FOUND, "해당 임무가 없습니다."),
    // 서버 내부 오류 (500 Internal Server Error)
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    // 필요한 다른 오류 코드 추가...

    private final HttpStatus status;
    private final String message; //에러 메시지
}