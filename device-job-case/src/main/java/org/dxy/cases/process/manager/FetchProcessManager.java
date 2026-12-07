package org.dxy.cases.process.manager;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.process.handler.DeviceResultHandler;
import org.dxy.cases.process.migrate.MigrateProcessActions;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.process.Process;
import org.dxy.domain.model.aggregate.process.spec.FetchProcessSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.id.ProcessId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.ProcessRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * FETCH（回迁）流程管理器：只在启动时接收 Task。
 */
@Component
@RequiredArgsConstructor
public class FetchProcessManager implements DeviceResultHandler {

    private final TaskRepository taskRepository;
    private final ProcessRepository processRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final TaskTerminationPolicy terminationPolicy;
    private final IdGenerator idGenerator;
    private final MigrateProcessActions actions;
    private final EventBus eventBus;

    @Override
    public ProcessType processType() {
        return ProcessType.FETCH;
    }

    public void start(Task task) {
        if (task == null || !(task.getSpec() instanceof MigrateSpec spec)) {
            return;
        }
        Process process = Process.create(ProcessId.builder().value(idGenerator.generateId()).build(),
                task.getTaskId(),
                new FetchProcessSpec(spec.discId(), spec.driveId(), spec.logicalDiscId()));
        processRepository.save(process);
        try {
            actions.bindDisc(task);
            check(task);
            actions.reserveDrive(task);
            check(task);
            if (!discAlreadyInDrive(spec)) {
                actions.rotateSource(task);
                check(task);
                actions.openSource(task);
                check(task);
                actions.pickDisc(task);
                check(task);
                actions.closeSource(task);
                check(task);
                actions.carryToDrive(task);
                check(task);
                actions.ejectTrayLoad(task);
                check(task);
                actions.placeToDrive(task);
                check(task);
                actions.retractTrayLoad(task);
                check(task);
            }
            actions.execute(task);
            check(task);
            if (spec.returnMode() != MigrateReturnMode.KEEP_DISC) {
                actions.ejectTrayReturn(task);
                check(task);
                actions.pickFromDrive(task);
                check(task);
                actions.retractTrayReturn(task);
                check(task);
                actions.rotateHome(task);
                check(task);
                actions.openHome(task);
                check(task);
                actions.carryHome(task);
                check(task);
                actions.placeHome(task);
                check(task);
                actions.closeHome(task);
                check(task);
            }
            task.complete("SUCCESS");
            taskRepository.update(task);
            task.pullEvents().forEach(eventBus::post);
            process.complete();
            processRepository.save(process);
        } catch (RuntimeException ex) {
            process.fail();
            processRepository.save(process);
            Task latest = taskRepository.getById(task.getTaskId());
            if (latest != null && latest.getStatus() == TaskStatus.RUNNING) {
                terminationPolicy.onFailure(task.getTaskId(), spec.driveId(),
                        "PROCESS_FAILED", ex.getMessage() != null ? ex.getMessage() : "流程执行失败");
            }
        }
    }

    private boolean discAlreadyInDrive(MigrateSpec spec) {
        if (spec.returnMode() != MigrateReturnMode.KEEP_DISC) {
            return false;
        }
        Disc disc = discRepository.getById(spec.discId());
        return disc != null
                && disc.getCurrentLocation() instanceof DiscLocation.InDrive inDrive
                && inDrive.driveId().equals(spec.driveId());
    }

    private void check(Task task) {
        Task latest = taskRepository.getById(task.getTaskId());
        if (latest == null || latest.getStatus() != TaskStatus.RUNNING) {
            throw new IllegalStateException("任务已终止");
        }
    }
}
