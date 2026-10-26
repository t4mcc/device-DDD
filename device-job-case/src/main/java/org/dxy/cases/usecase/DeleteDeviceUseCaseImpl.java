package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.DeleteDeviceUseCase;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceLifecyclePort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.springframework.stereotype.Component;

/**
 * 删除设备：设备不存在、持锁或存在活动任务时拒绝。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeleteDeviceUseCaseImpl implements DeleteDeviceUseCase {

    private final DeviceRepository deviceRepository;
    private final TaskRepository taskRepository;
    private final DeviceLifecyclePort deviceLifecyclePort;

    @Override
    public void execute(DeviceId deviceId) {
        Device device = deviceRepository.load(deviceId);
        if (device == null) {
            throw new IllegalStateException("设备不存在: " + deviceId.value());
        }
        if (device.getLockOwnerTaskId() != null) {
            throw new IllegalStateException("设备正在执行任务，无法删除: " + deviceId.value());
        }
        if (taskRepository.existsActiveByDevice(deviceId)) {
            throw new IllegalStateException("设备存在运行中或待执行任务，无法删除: " + deviceId.value());
        }
        deviceLifecyclePort.delete(deviceId);
        log.info("[删除设备] 完成 | deviceId={}", deviceId.value());
    }
}
