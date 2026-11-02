package org.dxy.cases.execution;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DeviceResult;

/**
 * 单步任务执行结果收敛。
 */
public final class TaskExecutorSupport {

    private TaskExecutorSupport() {
    }

    public static void finish(Task task, DeviceResult result) {
        if (result != null && result.isSuccess()) {
            task.complete("SUCCESS");
            return;
        }
        String code = result != null && result.getErrorCode() != null
                ? result.getErrorCode() : "DEVICE_ACTION_FAILED";
        String message = result != null && result.getMessage() != null
                ? result.getMessage() : "设备动作执行失败";
        task.fail(code, message);
    }
}
