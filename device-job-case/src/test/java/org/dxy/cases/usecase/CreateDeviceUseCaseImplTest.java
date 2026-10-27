package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.domain.command.device.RegisterDeviceCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.DeviceComposition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionStore;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.service.DeviceProvisioningFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateDeviceUseCaseImplTest {

    private DeviceExecution deviceExecution;
    private DeviceProvisioningFactory factory;
    private DeviceProvisionStore store;
    private DeviceRepository deviceRepository;
    private IdGenerator idGenerator;
    private CreateDeviceUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        deviceExecution = mock(DeviceExecution.class);
        factory = mock(DeviceProvisioningFactory.class);
        store = mock(DeviceProvisionStore.class);
        deviceRepository = mock(DeviceRepository.class);
        idGenerator = mock(IdGenerator.class);
        useCase = new CreateDeviceUseCaseImpl(deviceExecution, factory, store,
                deviceRepository, idGenerator, new EventBus());
    }

    @Test
    void 新设备由应用层生成ID并编排() {
        when(idGenerator.generateId()).thenReturn(99L);
        when(deviceRepository.load(any())).thenReturn(null);
        when(deviceExecution.readDeviceModel("10.0.0.9", 9001)).thenReturn("CDL-300");
        when(store.hasResources(99L)).thenReturn(false);
        DeviceComposition plan = plan(99L, "设备A");
        when(factory.create(99L, "设备A", "10.0.0.9", 9001, DeviceModel.CDL_300, true))
                .thenReturn(plan);

        DeviceId id = useCase.execute(RegisterDeviceCommand.builder()
                .deviceName("设备A").ip("10.0.0.9").port(9001).build());

        assertEquals(99L, id.value());
        verify(store).save(plan);
        verify(factory).create(99L, "设备A", "10.0.0.9", 9001, DeviceModel.CDL_300, true);
    }

    @Test
    void 新设备ID已存在时失败() {
        when(deviceRepository.load(any())).thenReturn(mock(Device.class));

        assertThrows(IllegalStateException.class, () -> useCase.execute(
                RegisterDeviceCommand.builder().ip("10.0.0.9").port(9001).build()));
        verify(factory, never()).create(anyLong(), any(), any(), any(), any(), anyBoolean());
    }

    private DeviceComposition plan(long id, String name) {
        Device device = Device.register(DeviceId.builder().value(id).build(),
                "10.0.0.9", 9001, DeviceModel.CDL_300);
        return new DeviceComposition(device, List.of(), List.of(), List.of(), name);
    }
}
