package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionPort;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateDeviceUseCaseImplTest {

    private DeviceExecution deviceExecution;
    private DeviceProvisionPort provisionPort;
    private DeviceRepository deviceRepository;
    private IdGenerator idGenerator;
    private CreateDeviceUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        deviceExecution = mock(DeviceExecution.class);
        provisionPort = mock(DeviceProvisionPort.class);
        deviceRepository = mock(DeviceRepository.class);
        idGenerator = mock(IdGenerator.class);
        useCase = new CreateDeviceUseCaseImpl(deviceExecution, provisionPort,
                deviceRepository, idGenerator, new EventBus());
    }

    @Test
    void 已存在设备时拒绝添加() {
        when(deviceRepository.load(any())).thenReturn(mock(Device.class));

        RegisterDeviceCommand command = RegisterDeviceCommand.builder()
                .deviceId(DeviceId.builder().value(1L).build())
                .ip("127.0.0.1").port(9000)
                .build();

        assertThrows(IllegalStateException.class, () -> useCase.execute(command));
        verify(provisionPort, never()).provision(anyLong(), any(), any(), any());
    }

    @Test
    void 新设备按型号建档并返回ID() {
        when(deviceRepository.load(any())).thenReturn(null);
        when(idGenerator.generateId()).thenReturn(99L);
        when(deviceExecution.readDeviceModel("10.0.0.9", 9001)).thenReturn("CDL-600-12");
        when(provisionPort.provision(99L, "10.0.0.9", 9001, DeviceModel.CDL_600_12))
                .thenAnswer(invocation -> Device.register(
                        DeviceId.builder().value(99L).build(), "10.0.0.9", 9001, DeviceModel.CDL_600_12));

        DeviceId id = useCase.execute(RegisterDeviceCommand.builder()
                .ip("10.0.0.9").port(9001).build());

        assertEquals(99L, id.value());
        verify(provisionPort).provision(99L, "10.0.0.9", 9001, DeviceModel.CDL_600_12);
    }
}
