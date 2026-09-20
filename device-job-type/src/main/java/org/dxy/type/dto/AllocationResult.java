package org.dxy.type.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AllocationResult {

    private final boolean success;
    private final Long discId;
    private final Long driveId;
    private final String errorCode;
    private final String errorMessage;

    public static AllocationResult success(Long discId, Long driveId) {
        return new AllocationResult(true, discId, driveId, null, null);
    }

    public static AllocationResult fail(String errorCode, String errorMessage) {
        return new AllocationResult(false, null, null, errorCode, errorMessage);
    }
}
