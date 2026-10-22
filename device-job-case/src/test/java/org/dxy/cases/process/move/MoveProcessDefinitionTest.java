package org.dxy.cases.process.move;

import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.model.vo.id.TaskId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MOVE 状态机：显式转移、跳过旋转、乱序事件忽略。
 */
class MoveProcessDefinitionTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DeviceId DEV = DeviceId.builder().value(1L).build();

    @Test
    void loadSequenceTransitions() {
        MoveProcessDefinition definition = definition(0);
        ProcessContext context = context();

        assertEquals(MoveProcessAction.ACQUIRE_LOCK.name(),
                definition.actionFor(MoveProcessState.CREATED.name(), context));
        assertEquals(MoveProcessState.LOCKED.name(),
                definition.nextState(MoveProcessState.CREATED.name(), name(DeviceLockAcquiredEvent.class)));
        assertEquals(MoveProcessState.BOUND.name(),
                definition.nextState(MoveProcessState.LOCKED.name(), name(DiscBoundEvent.class)));
        assertEquals(MoveProcessState.ROTATED.name(),
                definition.nextState(MoveProcessState.BOUND.name(), name(DrumRotatedEvent.class)));
        assertEquals(MoveProcessState.SOURCE_OPENED.name(),
                definition.nextState(MoveProcessState.ROTATED.name(), name(MagazineOpenedEvent.class)));
        assertEquals(MoveProcessState.PICKED.name(),
                definition.nextState(MoveProcessState.SOURCE_OPENED.name(), name(DiscPickedEvent.class)));
        assertEquals(MoveProcessState.SOURCE_CLOSED.name(),
                definition.nextState(MoveProcessState.PICKED.name(), name(MagazineClosedEvent.class)));
        assertEquals(MoveProcessState.CARRIED.name(),
                definition.nextState(MoveProcessState.SOURCE_CLOSED.name(), name(DiscMovedEvent.class)));
        assertEquals(MoveProcessState.TRAY_EJECTED.name(),
                definition.nextState(MoveProcessState.CARRIED.name(), name(TrayEjectedEvent.class)));
        assertEquals(MoveProcessState.PLACED.name(),
                definition.nextState(MoveProcessState.TRAY_EJECTED.name(), name(DiscPlacedEvent.class)));
        assertEquals(MoveProcessState.TRAY_RETRACTED.name(),
                definition.nextState(MoveProcessState.PLACED.name(), name(TrayRetractedEvent.class)));
        assertEquals(MoveProcessAction.COMPLETE.name(),
                definition.actionFor(MoveProcessState.TRAY_RETRACTED.name(), context));
        assertTrue(definition.isCompletionAction(MoveProcessAction.COMPLETE.name()));
    }

    @Test
    void alignedSourceSkipsRotate() {
        MoveProcessDefinition definition = definition(1);
        ProcessContext context = context();

        assertEquals(MoveProcessAction.OPEN_SOURCE.name(),
                definition.actionFor(MoveProcessState.BOUND.name(), context));
        assertEquals(MoveProcessState.SOURCE_OPENED.name(),
                definition.nextState(MoveProcessState.BOUND.name(), name(MagazineOpenedEvent.class)));
    }

    @Test
    void unexpectedEventIsIgnored() {
        MoveProcessDefinition definition = definition(0);
        assertNull(definition.nextState(MoveProcessState.SOURCE_OPENED.name(), name(TrayRetractedEvent.class)));
        assertNull(definition.nextState("UNKNOWN_STATE", name(MagazineOpenedEvent.class)));
    }

    @Test
    void onlyPhysicalActionsAreCompensable() {
        MoveProcessDefinition definition = definition(0);
        assertTrue(definition.isCompensable(MoveProcessAction.PICK_DISC.name()));
        assertTrue(definition.isCompensable(MoveProcessAction.EJECT_TRAY.name()));
        assertFalse(definition.isCompensable(MoveProcessAction.ROTATE_TO_SOURCE.name()));
        assertFalse(definition.isCompensable(MoveProcessAction.ACQUIRE_LOCK.name()));
    }

    private MoveProcessDefinition definition(int currentColumn) {
        Device device = Device.register(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600);
        if (currentColumn > 0) {
            device.rotateDrum(TASK, currentColumn);
            device.pullEvents();
        }
        DeviceRepository repository = new DeviceRepository() {
            public Device load(DeviceId id) { return device; }
            public void save(Device d) { }
        };
        return new MoveProcessDefinition(null, repository);
    }

    private ProcessContext context() {
        Map<String, Object> map = new HashMap<>();
        map.put("deviceId", DEV.value());
        map.put("sourceLocation", "1,1,1,1");
        ProcessInstance instance = ProcessInstance.builder()
                .processId(TASK.value())
                .currentState(MoveProcessState.CREATED.name())
                .context(map)
                .build();
        return new ProcessContext(instance);
    }

    private static String name(Class<?> eventClass) {
        return eventClass.getSimpleName();
    }
}
