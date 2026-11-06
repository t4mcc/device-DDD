package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.file.FileArchivedEvent;
import org.dxy.domain.event.file.FileOnlineRemovedEvent;
import org.dxy.domain.event.file.FileOnlineRestoredEvent;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;

/**
 * 聚合根：文件归档状态。
 * <p>只维护 online（对象存储在线副本）和 archived（已归档到光盘）两个最终状态；
 * 进行中状态由任务负责，不进入本聚合。</p>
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
    /** 对象存储在线副本是否存在 */
    private boolean online;
    /** 是否已归档到光盘 */
    private boolean archived;

    private File(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath,
                 boolean online, boolean archived) {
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
        if (!online && !archived) {
            throw new IllegalStateException("文件不能同时没有在线副本和归档副本: " + fileId.value());
        }
        this.fileId = fileId;
        this.logicalDiscId = logicalDiscId;
        this.fileSize = fileSize;
        this.filePath = filePath;
        this.online = online;
        this.archived = archived;
    }

    /** 文件入盘后只有在线副本，尚未归档。 */
    public static File create(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath) {
        return new File(fileId, logicalDiscId, fileSize, filePath, true, false);
    }

    public static File load(FileId fileId, LogicalDiscId logicalDiscId, long fileSize, String filePath,
                            boolean online, boolean archived) {
        return new File(fileId, logicalDiscId, fileSize, filePath, online, archived);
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
            throw new IllegalStateException("文件尚未归档，不能清理在线副本: " + fileId.value());
        }
        if (!online) {
            return;
        }
        online = false;
        addEvent(FileOnlineRemovedEvent.builder().fileId(fileId).logicalDiscId(logicalDiscId).build());
    }

    /** 回迁成功后恢复在线副本；重复调用幂等。 */
    public void markOnlineRestored() {
        if (online) {
            return;
        }
        online = true;
        addEvent(FileOnlineRestoredEvent.builder().fileId(fileId).logicalDiscId(logicalDiscId).build());
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isOnline() {
        return online;
    }
}
