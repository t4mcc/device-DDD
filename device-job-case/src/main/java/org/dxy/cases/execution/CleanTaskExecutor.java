package org.dxy.cases.execution;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.aggregate.File;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.CleanSpec;
import org.dxy.domain.model.vo.DeviceResult;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.port.ObjectStorage;
import org.dxy.domain.port.repository.FileRepository;
import org.springframework.stereotype.Component;

/**
 * 清理任务执行器：删除对象存储文件，成功后才完成任务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CleanTaskExecutor implements TaskExecutor {

    private final ObjectStorage objectStorage;
    private final FileRepository fileRepository;

    @Override
    public boolean supports(TaskType taskType) {
        return taskType == TaskType.CLEAN;
    }

    @Override
    public void execute(Task task) {
        CleanSpec spec = (CleanSpec) task.getSpec();
        for (FileId fileId : spec.fileIds()) {
            File file = fileRepository.findById(fileId).orElse(null);
            if (file == null) {
                task.fail("FILE_NOT_FOUND", "文件不存在: " + fileId.value());
                return;
            }
            if (!file.isArchived()) {
                task.fail("FILE_NOT_ARCHIVED", "文件尚未归档，不能清理在线副本: " + fileId.value());
                return;
            }
        }
        DeviceResult result = objectStorage.delete(spec.fileIds());
        if (result != null && result.isSuccess()) {
            task.complete("SUCCESS");
        } else {
            String code = result != null && result.getErrorCode() != null
                    ? result.getErrorCode() : "CLEAN_FAILED";
            String message = result != null && result.getMessage() != null
                    ? result.getMessage() : "清理对象存储失败";
            task.fail(code, message);
        }
    }
}
