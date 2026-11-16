package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.file.FileArchivedEvent;
import org.dxy.domain.event.file.FileOnlineRemovedEvent;
import org.dxy.domain.event.file.FileOnlineRestoredEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.id.FileId;

import java.util.Objects;

/**
 * 聚合根：文件。
 * <p>维护文件整体信息和 online（对象存储在线副本）/ archived（已归档到光盘）两个最终状态。
 * 文件块不进入聚合，按需从仓储读取；文件通过文件块与一个或多个逻辑盘建立存储映射。</p>
 */
@Getter
public class File extends Aggregate {

    /** 文件ID */
    private final FileId fileId;
    /** 文件大小（字节） */
    private final long fileSize;
    /** 文件路径 */
    private final String filePath;
    /** 是否跨盘文件 */
    private final boolean crossDisc;
    /** 对象存储在线副本是否存在 */
    private boolean online;
    /** 是否已归档到光盘 */
    private boolean archived;

    private File(FileId fileId, long fileSize, String filePath, boolean crossDisc,
                 boolean online, boolean archived) {
        if (fileId == null) {
            throw new IllegalArgumentException("文件ID不能为空");
        }
        if (fileSize <= 0) {
            throw new IllegalArgumentException("文件大小必须大于0: " + fileId.value());
        }
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("文件路径不能为空: " + fileId.value());
        }
        if (!online && !archived) {
            throw new DomainException("文件不能同时没有在线副本和归档副本: " + fileId.value());
        }
        this.fileId = fileId;
        this.fileSize = fileSize;
        this.filePath = filePath;
        this.crossDisc = crossDisc;
        this.online = online;
        this.archived = archived;
    }

    /** 文件入盘后只有在线副本，尚未归档。 */
    /** crossDisc 必须由归档后 FileBlock 的实际位置推导。 */
    public static File create(FileId fileId, long fileSize, String filePath, boolean crossDisc) {
        return new File(fileId, fileSize, filePath, crossDisc, true, false);
    }

    public static File load(FileId fileId, long fileSize, String filePath, boolean crossDisc,
                            boolean online, boolean archived) {
        return new File(fileId, fileSize, filePath, crossDisc, online, archived);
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
        addEvent(FileArchivedEvent.builder().fileId(fileId).build());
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
        addEvent(FileOnlineRemovedEvent.builder().fileId(fileId).build());
    }

    /** 回迁成功后恢复在线副本；重复调用幂等。 */
    public void markOnlineRestored() {
        if (online) {
            return;
        }
        online = true;
        addEvent(FileOnlineRestoredEvent.builder().fileId(fileId).build());
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isOnline() {
        return online;
    }

    /** 是否跨盘文件；回迁等流程可据此选择业务分支。 */
    public boolean isCrossDisc() {
        return crossDisc;
    }
}
