package org.dxy.infrastructure.cleanup;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.FileCleanupRequest;
import org.dxy.domain.port.FileCleanupPort;
import org.springframework.stereotype.Component;

/**
 * 异步文件清理桩实现：接真实文件系统时替换。
 */
@Slf4j
@Component
public class DefaultFileCleanupAdapter implements FileCleanupPort {

    @Override
    public DeviceResult requestCleanup(FileCleanupRequest request) {
        log.info("[文件清理] 已提交异步请求 | requestId={}, logicalDiscId={}, files={}",
                request.requestId(), request.logicalDiscId().value(), request.fileIds().size());
        return DeviceResult.ok();
    }
}
