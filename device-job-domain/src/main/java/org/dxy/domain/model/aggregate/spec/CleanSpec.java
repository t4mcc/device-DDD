package org.dxy.domain.model.aggregate.spec;

import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.FileId;

import java.util.List;

/**
 * 清理任务：删除指定文件的对象存储在线副本。
 */
public record CleanSpec(List<FileId> fileIds) implements TaskSpec {

    public CleanSpec {
        if (fileIds == null || fileIds.isEmpty()) {
            throw new IllegalArgumentException("清理任务必须指定至少一个文件");
        }
        fileIds = List.copyOf(fileIds);
    }

    @Override
    public TaskType type() {
        return TaskType.CLEAN;
    }
}
