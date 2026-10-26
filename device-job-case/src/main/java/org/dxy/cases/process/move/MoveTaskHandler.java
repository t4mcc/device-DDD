package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Aggregate;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.DiscMoveContext;
import org.dxy.domain.service.DiscMoveResult;
import org.dxy.domain.service.DiscMoveService;
import org.springframework.stereotype.Component;

/**
 * MOVE 任务处理：应用层加载聚合、构造上下文并调用 DiscMoveService。
 * <p>MOVE 不再经过 Process Manager；持久化/事件/终态由本处理器负责。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MoveTaskHandler {

    private final TaskRepository taskRepository;
    private final DiscRepository discRepository;
    private final DeviceRepository deviceRepository;
    private final MagazineRepository magazineRepository;
    private final DriveRepository driveRepository;
    private final DiscMoveService discMoveService;
    private final TaskTerminationPolicy terminationPolicy;
    private final EventBus eventBus;

    public void handle(TaskId taskId) {
        Task task = taskRepository.getById(taskId).orElse(null);
        if (task == null) {
            return;
        }
        MoveSpec spec = task.getSpec() instanceof MoveSpec m ? m : null;
        if (spec == null || task.getDeviceId() == null) {
            terminationPolicy.onFailure(taskId, spec != null ? spec.driveId() : null,
                    "MOVE_REQUEST_INVALID", "缺少 MoveSpec 或 deviceId");
            return;
        }
        Disc disc = discRepository.getById(spec.discId());
        if (disc == null) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "DISC_NOT_FOUND",
                    "光盘不存在: " + spec.discId().value());
            return;
        }
        if (!(disc.getCurrentLocation() instanceof DiscLocation.InMagazineSlot from)) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "INVALID_SOURCE",
                    "光盘不在盘匣槽位: " + disc.getCurrentLocation());
            return;
        }
        Magazine source = magazineRepository.getById(from.magazineId());
        Drive drive = driveRepository.getById(spec.driveId());
        DiscLocation.InDrive to = new DiscLocation.InDrive(spec.driveId());
        if (source == null || drive == null) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "RESOURCE_NOT_FOUND",
                    "源盘匣或目标光驱不存在");
            return;
        }
        Device device = deviceRepository.load(task.getDeviceId());
        if (device == null) {
            terminationPolicy.onFailure(taskId, spec.driveId(), "DEVICE_NOT_FOUND",
                    "设备不存在: " + task.getDeviceId().value());
            return;
        }
        device.acquireLock(taskId);
        save(device);
        if (!device.isLockedBy(taskId)) {
            log.warn("[MoveTaskHandler] device lock rejected | taskId={}", taskId.value());
            // 抢锁失败必须落终态，否则任务会一直停在 RUNNING 并阻塞该设备的后续任务
            terminationPolicy.onFailure(taskId, spec.driveId(), "DEVICE_LOCK_REJECTED",
                    "设备执行权被占用");
            return;
        }

        DiscMoveContext.SlotToDrive context = new DiscMoveContext.SlotToDrive(
                taskId, disc, device, source, from, drive, to);
        DiscMoveResult result = discMoveService.move(context);

        save(device);
        save(source);
        save(drive);
        save(disc);
        result.events().forEach(eventBus::post);

        if (result.success()) {
            task.complete("SUCCESS");
            taskRepository.update(task);
            // 先释放执行权再发完成事件：完成事件会同步触发下一个任务调度
            device.releaseLock(taskId);
            save(device);
            postTaskEvents(task);
        } else {
            terminationPolicy.onFailure(taskId, spec.driveId(),
                    result.errorCode(), result.message());
        }
    }

    private void postTaskEvents(Task task) {
        for (DomainEvent event : task.pullEvents()) {
            eventBus.post(event);
        }
    }

    private void save(Aggregate aggregate) {
        if (aggregate instanceof Device d) {
            deviceRepository.save(d);
        } else if (aggregate instanceof Magazine m) {
            magazineRepository.save(m);
        } else if (aggregate instanceof Drive d) {
            driveRepository.save(d);
        } else if (aggregate instanceof Disc d) {
            discRepository.save(d);
        }
        for (DomainEvent event : aggregate.pullEvents()) {
            eventBus.post(event);
        }
    }
}
