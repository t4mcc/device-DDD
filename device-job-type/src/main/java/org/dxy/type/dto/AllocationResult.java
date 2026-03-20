package org.dxy.type.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.dxy.type.constant.AllocationFailReason;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/3/20 22:39
 */
@Getter
@RequiredArgsConstructor
public class AllocationResult {

    private final boolean success;
    private final Long discId;
    private final Long driveId;
    private final AllocationFailReason reason;

    // ✅ 成功
    public static AllocationResult success(Long discId, Long driveId) {
        return new AllocationResult(true, discId, driveId, null);
    }

    // ❌ 失败
    public static AllocationResult fail(AllocationFailReason reason) {
        return new AllocationResult(false, null, null, reason);
    }

}
