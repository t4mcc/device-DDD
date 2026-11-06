package org.dxy.type.dto.task;

import java.util.List;

/**
 * 清理任务请求：目标文件ID集合。
 */
public record CleanTaskRequest(List<Long> fileIds) {
}
