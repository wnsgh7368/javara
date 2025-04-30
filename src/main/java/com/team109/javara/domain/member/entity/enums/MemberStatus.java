package com.team109.javara.domain.member.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MemberStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    NOT_AVAILABLE("Not Available"),
    TRACKING("Tracking"),
    CITIZEN("Citizen")
    ;

    private final String displayName;

    public String getDisplayName() {
        return displayName;
    }
}