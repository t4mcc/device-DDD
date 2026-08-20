package org.dxy.domain.model.aggregate;

import lombok.Getter;
import org.dxy.domain.event.burn.BurnProcessBurnedEvent;
import org.dxy.domain.event.burn.BurnProcessMovedEvent;
import org.dxy.domain.event.burn.BurnProcessReturnedEvent;
import org.dxy.domain.event.burn.BurnProcessStartedEvent;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.type.constant.ProcessStatus;
import org.dxy.type.constant.ProcessStep;

@Getter
public class BurnProcess extends Aggregate {

    private ProcessId processId;
    private ProcessStep currentStep;
    private ProcessStatus status;
    private DiscId discId;
    private DriveId driveId;
    private String errorCode;
    private String errorReason;

    protected BurnProcess() {}

    public static BurnProcess start(ProcessId processId, DiscId discId, DriveId driveId) {
        BurnProcess process = new BurnProcess();
        process.processId = processId;
        process.discId = discId;
        process.driveId = driveId;
        process.currentStep = ProcessStep.MOVING;
        process.status = ProcessStatus.RUNNING;
        process.addEvent(BurnProcessStartedEvent.builder()
                .processId(processId)
                .discId(discId)
                .driveId(driveId)
                .build());
        return process;
    }

    public void confirmMoved() {
        if (this.currentStep != ProcessStep.MOVING) {
            throw new IllegalStateException("Cannot confirm move at step: " + this.currentStep);
        }
        this.currentStep = ProcessStep.BURNING;
        addEvent(BurnProcessMovedEvent.builder()
                .processId(processId)
                .build());
    }

    public void confirmBurned() {
        if (this.currentStep != ProcessStep.BURNING) {
            throw new IllegalStateException("Cannot confirm burn at step: " + this.currentStep);
        }
        this.currentStep = ProcessStep.RETURNING;
        addEvent(BurnProcessBurnedEvent.builder()
                .processId(processId)
                .build());
    }

    public void confirmReturned() {
        if (this.currentStep != ProcessStep.RETURNING) {
            throw new IllegalStateException("Cannot confirm return at step: " + this.currentStep);
        }
        this.currentStep = ProcessStep.FINISHED;
        this.status = ProcessStatus.SUCCEEDED;
        addEvent(BurnProcessReturnedEvent.builder()
                .processId(processId)
                .build());
    }

    public void complete() {
        this.currentStep = ProcessStep.FINISHED;
        this.status = ProcessStatus.SUCCEEDED;
    }

    public void fail(String errorCode, String errorReason) {
        this.status = ProcessStatus.FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
    }

    public static BurnProcess load(ProcessId processId, ProcessStep currentStep, ProcessStatus status,
                                   DiscId discId, DriveId driveId,
                                   String errorCode, String errorReason) {
        BurnProcess process = new BurnProcess();
        process.processId = processId;
        process.currentStep = currentStep;
        process.status = status;
        process.discId = discId;
        process.driveId = driveId;
        process.errorCode = errorCode;
        process.errorReason = errorReason;
        return process;
    }
}
