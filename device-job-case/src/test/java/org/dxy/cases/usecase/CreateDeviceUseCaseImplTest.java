package org.dxy.cases.usecase;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.support.TransactionRunner;
import org.dxy.domain.command.device.CreateDeviceCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.DeviceComposition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.cases.port.out.DeviceExecution;
import org.dxy.domain.port.repository.DeviceProvisionStore;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.model.DeviceCompositionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CreateDeviceUseCaseImplTest {

    private DeviceExecution deviceExecution;
    private DeviceCompositionFactory factory;
    private DeviceProvisionStore store;
    private IdGenerator idGenerator;
    private CreateDeviceUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        deviceExecution = mock(DeviceExecution.class);
        factory = mock(DeviceCompositionFactory.class);
        store = mock(DeviceProvisionStore.class);
        idGenerator = mock(IdGenerator.class);
        TransactionRunner transactionRunner = mock(TransactionRunner.class);
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(0)).run();
            return null;
        }).when(transactionRunner).run(any(Runnable.class));
        useCase = new CreateDeviceUseCaseImpl(deviceExecution, factory, store,
                mock(DeviceRepository.class), idGenerator, new EventBus(), transactionRunner);
    }

    @Test
    void 新设备由应用层生成ID并编排() {
        DeviceId deviceId = DeviceId.builder().value(99L).build();
        when(idGenerator.generateId()).thenReturn(99L);
        when(deviceExecution.readDeviceModel("10.0.0.9", 9001)).thenReturn("CDL-300");
        DeviceComposition composition = composition(99L);
        when(factory.create(deviceId, "10.0.0.9", 9001, DeviceModel.CDL_300))
                .thenReturn(composition);

        DeviceId id = useCase.execute(CreateDeviceCommand.builder()
                .deviceName("设备A").ip("10.0.0.9").port(9001).build());

        assertEquals(99L, id.value());
        verify(store).save(composition, "设备A");
        verify(factory).create(deviceId, "10.0.0.9", 9001, DeviceModel.CDL_300);
    }

    private DeviceComposition composition(long id) {
        Device device = Device.create(DeviceId.builder().value(id).build(),
                "10.0.0.9", 9001, DeviceModel.CDL_300);
        return new DeviceComposition(device, List.of(), List.of(), List.of());
    }
}
