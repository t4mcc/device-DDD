package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.file.FileArchivedEvent;
import org.dxy.domain.event.file.FileOnlineRemovedEvent;
import org.dxy.domain.event.file.FileOnlineRestoredEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

import java.util.Objects;

/**
 * 聚合根：文件。
 * <p>维护文件在逻辑盘中的顺序，以及 online（对象存储在线副本）和 archived（已归档到光盘）
 * 两个最终状态；文件块数量可能很大，不进入聚合，按需从仓储读取。进行中状态由任务负责。</p>
 */
@Getter
public class File extends Aggregate {

    /** 文件ID */
    private final FileId fileId;
    /** 所属逻辑盘 */
    private final LogicalDiscId logicalDiscId;
    /** 文件大小（字节） */
    private final long fileSize;
    /** 文件路径 */
    private final String filePath;
    /** 文件在逻辑盘中的顺序（1 基） */
    private final int sequenceNo;
    /** 对象存储在线副本是否存在 */
    private boolean online;
    /** 是否已归档到光盘 */
    private boolean archived;
    /** 是否已发起异步清理请求 */
    private boolean cleanupRequested;

    private File(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath,
                 int sequenceNo, boolean online, boolean archived, boolean cleanupRequested) {
        if (fileId == null) {
            throw new IllegalArgumentException("文件ID不能为空");
        }
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (fileSize <= 0) {
            throw new IllegalArgumentException("文件大小必须大于0: " + fileId.value());
        }
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("文件路径不能为空: " + fileId.value());
        }
        if (sequenceNo <= 0) {
            throw new IllegalArgumentException("文件顺序必须大于0: " + fileId.value());
        }
        if (!online && !archived) {
            throw new DomainException("文件不能同时没有在线副本和归档副本: " + fileId.value());
        }
        this.fileId = fileId;
        this.logicalDiscId = logicalDiscId;
        this.fileSize = fileSize;
        this.filePath = filePath;
        this.sequenceNo = sequenceNo;
        this.online = online;
        this.archived = archived;
        this.cleanupRequested = cleanupRequested;
    }

    /** 文件入盘后只有在线副本，尚未归档。 */
    public static File create(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath,
                              int sequenceNo) {
        return new File(fileId, logicalDiscId, fileSize, filePath, sequenceNo, true, false, false);
    }

    public static File load(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath,
                            int sequenceNo, boolean online, boolean archived, boolean cleanupRequested) {
        return new File(fileId, logicalDiscId, fileSize, filePath, sequenceNo, online, archived, cleanupRequested);
    }

    /**
     * 比较文件元数据，用于 MQ 幂等判断；文件块由仓储单独比较。
     */
    public boolean sameContent(long fileSize, String filePath) {
        return this.fileSize == fileSize && Objects.equals(this.filePath, filePath);
    }

    /** 刻录成功后标记已归档；重复调用幂等。 */
    public void markArchived() {
        if (archived) {
            return;
        }
        archived = true;
        addEvent(FileArchivedEvent.builder().fileId(fileId).logicalDiscId(logicalDiscId).build());
    }

    /** 清理成功后移除在线副本；必须已归档，避免出现 false,false。 */
    public void markOnlineRemoved() {
        if (!archived) {
            throw new DomainException("文件尚未归档，不能清理在线副本: " + fileId.value());
        }
        if (!online) {
            return;
        }
        online = false;
        cleanupRequested = true;
        addEvent(FileOnlineRemovedEvent.builder().fileId(fileId).logicalDiscId(logicalDiscId).build());
    }

    /** 标记已向上层文件系统发起异步清理请求。 */
    public void markCleanupRequested() {
        if (!archived) {
            throw new DomainException("文件尚未归档，不能发起清理: " + fileId.value());
        }
        cleanupRequested = true;
    }

    /** 回迁成功后恢复在线副本；重复调用幂等。 */
    public void markOnlineRestored() {
        if (online) {
            return;
        }
        online = true;
        cleanupRequested = false;
        addEvent(FileOnlineRestoredEvent.builder().fileId(fileId).logicalDiscId(logicalDiscId).build());
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isOnline() {
        return online;
    }
}
