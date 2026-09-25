package org.dxy.type.dto.task;

/** 人工恢复异常光盘请求 */
public record RecoverDiscRequest(
        Long discId,
        Integer column,
        Integer layer,
        Integer slot,
        Integer discIndex,
        String handler
) {
}
