package org.dxy.domain.port;

import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.id.FileId;

import java.util.List;

/**
 * 对象存储端口：清理/恢复文件在线副本的外部 I/O。
 */
public interface ObjectStorage {

    /** 删除对象存储中的文件；返回执行结果。 */
    DeviceResult delete(List<FileId> fileIds);
}
