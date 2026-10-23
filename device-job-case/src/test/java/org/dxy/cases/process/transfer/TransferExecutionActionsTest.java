package org.dxy.cases.process.transfer;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.burn.BurnProcessAction;
import org.dxy.cases.process.burn.BurnProcessActions;
import org.dxy.cases.process.burn.BurnProcessDefinition;
import org.dxy.cases.process.burn.BurnProcessState;
import org.dxy.cases.process.migrate.MigrateProcessAction;
import org.dxy.cases.process.migrate.MigrateProcessActions;
import org.dxy.cases.process.migrate.MigrateProcessDefinition;
import org.dxy.cases.process.migrate.MigrateProcessState;
import org.dxy.cases.process.scan.ScanProcessAction;
import org.dxy.cases.process.scan.ScanProcessActions;
import org.dxy.cases.process.scan.ScanProcessDefinition;
import org.dxy.cases.process.scan.ScanProcessState;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.TaskType;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 三个 transfer 定义/动作独立执行，不再按 TaskType 分支。 */
class TransferExecutionActionsTest {

    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final MagazineRepository magazineRepository = mock(MagazineRepository.class);
    private final DriveRepository driveRepository = mock(DriveRepository.class);
    private final DiscRepository discRepository = mock(DiscRepository.class);
    private final StateSyncPolicy stateSyncPolicy = mock(StateSyncPolicy.class);
    private final DeviceExecution execution = mock(DeviceExecution.class);
    private final EventBus bus = new EventBus();
    private final ProcessContext context = new ProcessContext(ProcessInstance.builder()
            .processId(1L)
            .context(Map.of("taskId", 1L, "deviceId", 1L, "discId", 10L, "driveId", 20L))
            .build());

    @Test
    void burnDefinitionExecutesBurn() {
        BurnProcessActions actions = new BurnProcessActions(deviceRepository, magazineRepository,
                driveRepository, discRepository, execution, stateSyncPolicy, bus);
        BurnProcessDefinition definition = new BurnProcessDefinition(actions);
        when(execution.startBurn(DRIVE)).thenReturn(DeviceResult.ok());

        assertEquals("BURN", definition.key());
        assertEquals(Set.of(TaskType.BURN), definition.taskTypes());
        assertEquals(BurnProcessAction.EXECUTE.name(),
                definition.actionFor(BurnProcessState.LOAD_TRAY_RETRACTED.name(), context));

        definition.execute(BurnProcessAction.EXECUTE.name(), context);
        verify(execution).startBurn(DRIVE);
    }

    @Test
    void scanDefinitionExecutesScan() {
        ScanProcessActions actions = new ScanProcessActions(deviceRepository, magazineRepository,
                driveRepository, discRepository, execution, stateSyncPolicy, bus);
        ScanProcessDefinition definition = new ScanProcessDefinition(actions);
        when(execution.startScan(DRIVE)).thenReturn(DeviceResult.ok());

        assertEquals("SCAN", definition.key());
        assertEquals(Set.of(TaskType.SCAN), definition.taskTypes());
        assertEquals(ScanProcessAction.EXECUTE.name(),
                definition.actionFor(ScanProcessState.LOAD_TRAY_RETRACTED.name(), context));

        definition.execute(ScanProcessAction.EXECUTE.name(), context);
        verify(execution).startScan(DRIVE);
    }

    @Test
    void migrateDefinitionExecutesMigrate() {
        MigrateProcessActions actions = new MigrateProcessActions(deviceRepository, magazineRepository,
                driveRepository, discRepository, execution, stateSyncPolicy, bus);
        MigrateProcessDefinition definition = new MigrateProcessDefinition(actions);
        when(execution.startMigrate(DRIVE)).thenReturn(DeviceResult.ok());

        assertEquals("MIGRATE", definition.key());
        assertEquals(Set.of(TaskType.MIGRATE), definition.taskTypes());
        assertEquals(MigrateProcessAction.EXECUTE.name(),
                definition.actionFor(MigrateProcessState.LOAD_TRAY_RETRACTED.name(), context));

        definition.execute(MigrateProcessAction.EXECUTE.name(), context);
        verify(execution).startMigrate(DRIVE);
    }
}
