package org.dxy.cases.process.scan;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessDefinition;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.exec.ScanCompletedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

/** SCAN 独立流程定义：装载 → 扫描 → 归还。 */
@Component
@RequiredArgsConstructor
public class ScanProcessDefinition implements ProcessDefinition {

    private static final String KEY = "SCAN";

    private final ScanProcessActions actions;

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Set<TaskType> taskTypes() {
        return Set.of(TaskType.SCAN);
    }

    @Override
    public Duration timeout() {
        return Duration.ofMinutes(30);
    }

    @Override
    public int maxRetries() {
        return 1;
    }

    @Override
    public boolean isRetryable(String action) {
        return ScanProcessAction.OPEN_SOURCE.name().equals(action)
                || ScanProcessAction.CLOSE_SOURCE.name().equals(action)
                || ScanProcessAction.EJECT_TRAY_LOAD.name().equals(action)
                || ScanProcessAction.EJECT_TRAY_RETURN.name().equals(action);
    }

    @Override
    public String initialState() {
        return ScanProcessState.CREATED.name();
    }

    @Override
    public String nextState(String currentState, String eventType) {
        ScanProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> is(eventType, DeviceLockAcquiredEvent.class) ? ScanProcessState.LOCKED.name() : null;
            case LOCKED -> is(eventType, DiscBoundEvent.class) ? ScanProcessState.BOUND.name() : null;
            case BOUND -> is(eventType, DriveReservedEvent.class) ? ScanProcessState.RESERVED.name() : null;
            case RESERVED -> is(eventType, DrumRotatedEvent.class) ? ScanProcessState.SOURCE_ROTATED.name() : null;
            case SOURCE_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? ScanProcessState.SOURCE_OPENED.name() : null;
            case SOURCE_OPENED -> is(eventType, DiscPickedEvent.class) ? ScanProcessState.SOURCE_PICKED.name() : null;
            case SOURCE_PICKED -> is(eventType, MagazineClosedEvent.class) ? ScanProcessState.SOURCE_CLOSED.name() : null;
            case SOURCE_CLOSED -> is(eventType, DiscMovedEvent.class) ? ScanProcessState.CARRIED_TO_DRIVE.name() : null;
            case CARRIED_TO_DRIVE -> is(eventType, TrayEjectedEvent.class) ? ScanProcessState.LOAD_TRAY_EJECTED.name() : null;
            case LOAD_TRAY_EJECTED -> is(eventType, DiscPlacedEvent.class) ? ScanProcessState.LOAD_PLACED.name() : null;
            case LOAD_PLACED -> is(eventType, TrayRetractedEvent.class) ? ScanProcessState.LOAD_TRAY_RETRACTED.name() : null;
            case LOAD_TRAY_RETRACTED -> is(eventType, ScanCompletedEvent.class) ? ScanProcessState.EXECUTED.name() : null;
            case EXECUTED -> is(eventType, TrayEjectedEvent.class) ? ScanProcessState.RETURN_TRAY_EJECTED.name() : null;
            case RETURN_TRAY_EJECTED -> is(eventType, DiscPickedEvent.class) ? ScanProcessState.RETURN_PICKED.name() : null;
            case RETURN_PICKED -> is(eventType, TrayRetractedEvent.class) ? ScanProcessState.RETURN_TRAY_RETRACTED.name() : null;
            case RETURN_TRAY_RETRACTED -> is(eventType, DrumRotatedEvent.class) ? ScanProcessState.HOME_ROTATED.name() : null;
            case HOME_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? ScanProcessState.HOME_OPENED.name() : null;
            case HOME_OPENED -> is(eventType, DiscMovedEvent.class) ? ScanProcessState.HOME_CARRIED.name() : null;
            case HOME_CARRIED -> is(eventType, DiscPlacedEvent.class) ? ScanProcessState.HOME_PLACED.name() : null;
            case HOME_PLACED -> is(eventType, MagazineClosedEvent.class) ? ScanProcessState.HOME_CLOSED.name() : null;
            default -> null;
        };
    }

    @Override
    public String actionFor(String currentState, ProcessContext context) {
        ScanProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> ScanProcessAction.ACQUIRE_LOCK.name();
            case LOCKED -> ScanProcessAction.BIND_DISC.name();
            case BOUND -> ScanProcessAction.RESERVE_DRIVE.name();
            case RESERVED -> ScanProcessAction.ROTATE_SOURCE.name();
            case SOURCE_ROTATED -> ScanProcessAction.OPEN_SOURCE.name();
            case SOURCE_OPENED -> ScanProcessAction.PICK_DISC.name();
            case SOURCE_PICKED -> ScanProcessAction.CLOSE_SOURCE.name();
            case SOURCE_CLOSED -> ScanProcessAction.CARRY_TO_DRIVE.name();
            case CARRIED_TO_DRIVE -> ScanProcessAction.EJECT_TRAY_LOAD.name();
            case LOAD_TRAY_EJECTED -> ScanProcessAction.PLACE_TO_DRIVE.name();
            case LOAD_PLACED -> ScanProcessAction.RETRACT_TRAY_LOAD.name();
            case LOAD_TRAY_RETRACTED -> ScanProcessAction.EXECUTE.name();
            case EXECUTED -> ScanProcessAction.EJECT_TRAY_RETURN.name();
            case RETURN_TRAY_EJECTED -> ScanProcessAction.PICK_FROM_DRIVE.name();
            case RETURN_PICKED -> ScanProcessAction.RETRACT_TRAY_RETURN.name();
            case RETURN_TRAY_RETRACTED -> ScanProcessAction.ROTATE_HOME.name();
            case HOME_ROTATED -> ScanProcessAction.OPEN_HOME.name();
            case HOME_OPENED -> ScanProcessAction.CARRY_HOME.name();
            case HOME_CARRIED -> ScanProcessAction.PLACE_HOME.name();
            case HOME_PLACED -> ScanProcessAction.CLOSE_HOME.name();
            case HOME_CLOSED -> ScanProcessAction.COMPLETE.name();
            default -> null;
        };
    }

    @Override
    public boolean isTerminal(String currentState) {
        return ScanProcessState.COMPLETED.name().equals(currentState);
    }

    @Override
    public boolean isCompletionAction(String action) {
        return ScanProcessAction.COMPLETE.name().equals(action);
    }

    @Override
    public void execute(String action, ProcessContext context) {
        if (action == null) {
            return;
        }
        switch (ScanProcessAction.valueOf(action)) {
            case ACQUIRE_LOCK -> actions.acquireLock(context);
            case BIND_DISC -> actions.bindDisc(context);
            case RESERVE_DRIVE -> actions.reserveDrive(context);
            case ROTATE_SOURCE -> actions.rotateSource(context);
            case OPEN_SOURCE -> actions.openSource(context);
            case PICK_DISC -> actions.pickDisc(context);
            case CLOSE_SOURCE -> actions.closeSource(context);
            case CARRY_TO_DRIVE -> actions.carryToDrive(context);
            case EJECT_TRAY_LOAD -> actions.ejectTrayLoad(context);
            case PLACE_TO_DRIVE -> actions.placeToDrive(context);
            case RETRACT_TRAY_LOAD -> actions.retractTrayLoad(context);
            case EXECUTE -> actions.execute(context);
            case EJECT_TRAY_RETURN -> actions.ejectTrayReturn(context);
            case PICK_FROM_DRIVE -> actions.pickFromDrive(context);
            case RETRACT_TRAY_RETURN -> actions.retractTrayReturn(context);
            case ROTATE_HOME -> actions.rotateHome(context);
            case OPEN_HOME -> actions.openHome(context);
            case CARRY_HOME -> actions.carryHome(context);
            case PLACE_HOME -> actions.placeHome(context);
            case CLOSE_HOME -> actions.closeHome(context);
            case COMPLETE -> actions.complete(context);
        }
    }

    private boolean is(String eventType, Class<?> eventClass) {
        return eventClass.getSimpleName().equals(eventType);
    }

    private ScanProcessState parseState(String state) {
        if (state == null) {
            return null;
        }
        try {
            return ScanProcessState.valueOf(state);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
