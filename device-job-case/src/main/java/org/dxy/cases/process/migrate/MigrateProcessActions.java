package org.dxy.cases.process.migrate;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.transfer.support.TransferLoadReturnSupport;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.exec.MigrationFailedEvent;
import org.dxy.domain.event.exec.MigrationStartedEvent;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.type.dto.DeviceResult;
import org.springframework.stereotype.Component;

/** MIGRATE 动作：装载/归还复用公共 helper，执行阶段只调用回迁。 */
@Component
@RequiredArgsConstructor
public class MigrateProcessActions {

    private final TransferLoadReturnSupport support;
    private final DeviceExecution deviceExecution;
    private final EventBus eventBus;

    public void acquireLock(ProcessContext context) { support.acquireLock(context); }
    public void bindDisc(ProcessContext context) { support.bindDisc(context); }
    public void reserveDrive(ProcessContext context) { support.reserveDrive(context); }
    public void rotateSource(ProcessContext context) { support.rotateSource(context); }
    public void openSource(ProcessContext context) { support.openSource(context); }
    public void pickDisc(ProcessContext context) { support.pickDisc(context); }
    public void closeSource(ProcessContext context) { support.closeSource(context); }
    public void carryToDrive(ProcessContext context) { support.carryToDrive(context); }
    public void ejectTrayLoad(ProcessContext context) { support.ejectTrayLoad(context); }
    public void placeToDrive(ProcessContext context) { support.placeToDrive(context); }
    public void retractTrayLoad(ProcessContext context) { support.retractTrayLoad(context); }

    public void execute(ProcessContext context) {
        DeviceResult result = deviceExecution.startMigrate(context.driveId());
        eventBus.post(MigrationStartedEvent.builder()
                .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                .discId(context.discId()).driveId(context.driveId()).build());
        if (result.isSuccess()) {
            eventBus.post(MigrationCompletedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId()).result("SUCCESS").build());
        } else {
            eventBus.post(MigrationFailedEvent.builder()
                    .deviceId(context.deviceIdRaw()).taskId(context.taskId())
                    .discId(context.discId()).driveId(context.driveId())
                    .errorCode(code(result)).reason(reason(result)).build());
        }
    }

    public void ejectTrayReturn(ProcessContext context) { support.ejectTrayReturn(context); }
    public void pickFromDrive(ProcessContext context) { support.pickFromDrive(context); }
    public void retractTrayReturn(ProcessContext context) { support.retractTrayReturn(context); }
    public void rotateHome(ProcessContext context) { support.rotateHome(context); }
    public void openHome(ProcessContext context) { support.openHome(context); }
    public void carryHome(ProcessContext context) { support.carryHome(context); }
    public void placeHome(ProcessContext context) { support.placeHome(context); }
    public void closeHome(ProcessContext context) { support.closeHome(context); }
    public void complete(ProcessContext context) { }

    private String code(DeviceResult result) {
        return result.getErrorCode() != null ? result.getErrorCode() : "EXECUTE_FAILED";
    }

    private String reason(DeviceResult result) {
        return result.getMessage() != null ? result.getMessage() : "执行失败";
    }
}
