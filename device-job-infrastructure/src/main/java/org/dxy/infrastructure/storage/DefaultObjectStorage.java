package org.dxy.infrastructure.storage;

import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.port.ObjectStorage;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 对象存储桩实现：接真实对象存储前始终返回成功。
 */
@Component
public class DefaultObjectStorage implements ObjectStorage {

    @Override
    public DeviceResult delete(List<FileId> fileIds) {
        return DeviceResult.ok();
    }
}
