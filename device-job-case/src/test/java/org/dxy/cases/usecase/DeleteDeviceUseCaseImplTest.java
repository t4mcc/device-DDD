package org.dxy.cases.usecase;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DeviceLifecyclePort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeleteDeviceUseCaseImplTest {

    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();

    private DeviceRepository deviceRepository;
    private TaskRepository taskRepository;
    private DeviceLifecyclePort lifecyclePort;
    private DeleteDeviceUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        deviceRepository = mock(DeviceRepository.class);
        taskRepository = mock(TaskRepository.class);
        lifecyclePort = mock(DeviceLifecyclePort.class);
        useCase = new DeleteDeviceUseCaseImpl(deviceRepository, taskRepository, lifecyclePort);
    }

    @Test
    void 设备不存在时失败() {
        when(deviceRepository.load(DEVICE)).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> useCase.execute(DEVICE));
        verify(lifecyclePort, never()).delete(DEVICE);
    }

    @Test
    void 设备持锁时拒绝删除() {
        Device device = mock(Device.class);
        when(deviceRepository.load(DEVICE)).thenReturn(device);
        when(device.getLockOwnerTaskId()).thenReturn(TaskId.builder().value(10L).build());

        assertThrows(IllegalStateException.class, () -> useCase.execute(DEVICE));
        verify(lifecyclePort, never()).delete(DEVICE);
    }

    @Test
    void 存在活动任务时拒绝删除() {
        Device device = mock(Device.class);
        when(deviceRepository.load(DEVICE)).thenReturn(device);
        when(taskRepository.existsActiveByDevice(DEVICE)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> useCase.execute(DEVICE));
        verify(lifecyclePort, never()).delete(DEVICE);
    }

    @Test
    void 空闲设备执行资源清理() {
        Device device = mock(Device.class);
        when(deviceRepository.load(DEVICE)).thenReturn(device);
        when(taskRepository.existsActiveByDevice(DEVICE)).thenReturn(false);

        useCase.execute(DEVICE);

        verify(lifecyclePort).delete(DEVICE);
    }
}
