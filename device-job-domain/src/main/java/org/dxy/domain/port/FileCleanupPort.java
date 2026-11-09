package org.dxy.domain.port;

import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.FileCleanupRequest;

/**
 * 异步文件清理端口：向上层文件系统提交清理请求，不占用设备任务队列。
 */
public interface FileCleanupPort {

    DeviceResult requestCleanup(FileCleanupRequest request);
}
