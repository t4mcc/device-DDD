package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.creation.TaskCreationStrategyRegistry;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.model.vo.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreateTaskUseCaseImplTest {

    @Test
    void 设备未激活时拒绝创建任务() {
        DeviceId deviceId = DeviceId.builder().value(1L).build();
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        Device device = mock(Device.class);
        when(deviceRepository.load(deviceId)).thenReturn(device);
        when(device.canDispatch()).thenReturn(false);

        CreateTaskUseCaseImpl useCase = new CreateTaskUseCaseImpl(
                mock(TaskRepository.class),
                deviceRepository,
                mock(DriveRepository.class),
                mock(IdGenerator.class),
                mock(TaskCreationStrategyRegistry.class),
                mock(TaskResourceResolver.class),
                new EventBus());

        CreateTaskCommand command = CreateTaskCommand.builder()
                .taskType(TaskType.BURN)
                .deviceId(deviceId)
                .build();

        assertThrows(IllegalStateException.class, () -> useCase.create(command));
    }
}
