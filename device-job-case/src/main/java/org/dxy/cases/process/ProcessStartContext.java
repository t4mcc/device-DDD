package org.dxy.cases.process;

import lombok.Builder;
import lombok.Data;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.TaskType;

/**
 * 启动流程的输入上下文（由 TaskDispatcher 构建）。
 */
@Data
@Builder
public class ProcessStartContext {

    private TaskId taskId;
    private TaskType taskType;
    private DeviceId deviceId;
    private DiscId discId;
    private DriveId driveId;
    private LogicalDiscId logicalDiscId;
    private DiscPosition sourceLocation;
    private DiscPosition homeLocation;
    private MigrateReturnMode migrateReturnMode;
    private boolean discAlreadyInDrive;
}
