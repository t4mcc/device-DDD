package org.dxy.cases.process.transfer;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessDefinition;
import org.dxy.domain.event.device.DeviceLockAcquiredEvent;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.exec.BurnCompletedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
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

/**
 * BURN/SCAN/MIGRATE 共享流程定义：装载 → 执行 → 归还。
 */
@Component
@RequiredArgsConstructor
public class TransferProcessDefinition implements ProcessDefinition {

    private static final String KEY = "TRANSFER";

    private static final Set<String> COMPENSABLE = Set.of(
            TransferProcessAction.OPEN_SOURCE.name(),
            TransferProcessAction.PICK_DISC.name(),
            TransferProcessAction.CARRY_TO_DRIVE.name(),
            TransferProcessAction.EJECT_TRAY_LOAD.name(),
            TransferProcessAction.PLACE_TO_DRIVE.name(),
            TransferProcessAction.OPEN_HOME.name(),
            TransferProcessAction.EJECT_TRAY_RETURN.name()
    );

    private final TransferProcessActions actions;

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Set<TaskType> taskTypes() {
        return Set.of(TaskType.BURN, TaskType.SCAN, TaskType.MIGRATE);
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
        return TransferProcessAction.OPEN_SOURCE.name().equals(action)
                || TransferProcessAction.CLOSE_SOURCE.name().equals(action)
                || TransferProcessAction.EJECT_TRAY_LOAD.name().equals(action)
                || TransferProcessAction.EJECT_TRAY_RETURN.name().equals(action);
    }

    @Override
    public String initialState() {
        return TransferProcessState.CREATED.name();
    }

    @Override
    public String nextState(String currentState, String eventType) {
        TransferProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> is(eventType, DeviceLockAcquiredEvent.class) ? TransferProcessState.LOCKED.name() : null;
            case LOCKED -> is(eventType, DiscBoundEvent.class) ? TransferProcessState.BOUND.name() : null;
            case BOUND -> is(eventType, DriveReservedEvent.class) ? TransferProcessState.RESERVED.name() : null;
            case RESERVED -> is(eventType, DrumRotatedEvent.class) ? TransferProcessState.SOURCE_ROTATED.name() : null;
            case SOURCE_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? TransferProcessState.SOURCE_OPENED.name() : null;
            case SOURCE_OPENED -> is(eventType, DiscPickedEvent.class) ? TransferProcessState.SOURCE_PICKED.name() : null;
            case SOURCE_PICKED -> is(eventType, MagazineClosedEvent.class) ? TransferProcessState.SOURCE_CLOSED.name() : null;
            case SOURCE_CLOSED -> is(eventType, DiscMovedEvent.class) ? TransferProcessState.CARRIED_TO_DRIVE.name() : null;
            case CARRIED_TO_DRIVE -> is(eventType, TrayEjectedEvent.class) ? TransferProcessState.LOAD_TRAY_EJECTED.name() : null;
            case LOAD_TRAY_EJECTED -> is(eventType, DiscPlacedEvent.class) ? TransferProcessState.LOAD_PLACED.name() : null;
            case LOAD_PLACED -> is(eventType, TrayRetractedEvent.class) ? TransferProcessState.LOAD_TRAY_RETRACTED.name() : null;
            case LOAD_TRAY_RETRACTED -> isAny(eventType, BurnCompletedEvent.class,
                    ScanCompletedEvent.class, MigrationCompletedEvent.class)
                    ? TransferProcessState.EXECUTED.name() : null;
            case EXECUTED -> is(eventType, TrayEjectedEvent.class) ? TransferProcessState.RETURN_TRAY_EJECTED.name() : null;
            case RETURN_TRAY_EJECTED -> is(eventType, DiscPickedEvent.class) ? TransferProcessState.RETURN_PICKED.name() : null;
            case RETURN_PICKED -> is(eventType, TrayRetractedEvent.class) ? TransferProcessState.RETURN_TRAY_RETRACTED.name() : null;
            case RETURN_TRAY_RETRACTED -> is(eventType, DrumRotatedEvent.class) ? TransferProcessState.HOME_ROTATED.name() : null;
            case HOME_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? TransferProcessState.HOME_OPENED.name() : null;
            case HOME_OPENED -> is(eventType, DiscMovedEvent.class) ? TransferProcessState.HOME_CARRIED.name() : null;
            case HOME_CARRIED -> is(eventType, DiscPlacedEvent.class) ? TransferProcessState.HOME_PLACED.name() : null;
            case HOME_PLACED -> is(eventType, MagazineClosedEvent.class) ? TransferProcessState.HOME_CLOSED.name() : null;
            default -> null;
        };
    }

    @Override
    public String actionFor(String currentState, ProcessContext context) {
        TransferProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> TransferProcessAction.ACQUIRE_LOCK.name();
            case LOCKED -> TransferProcessAction.BIND_DISC.name();
            case BOUND -> TransferProcessAction.RESERVE_DRIVE.name();
            case RESERVED -> TransferProcessAction.ROTATE_SOURCE.name();
            case SOURCE_ROTATED -> TransferProcessAction.OPEN_SOURCE.name();
            case SOURCE_OPENED -> TransferProcessAction.PICK_DISC.name();
            case SOURCE_PICKED -> TransferProcessAction.CLOSE_SOURCE.name();
            case SOURCE_CLOSED -> TransferProcessAction.CARRY_TO_DRIVE.name();
            case CARRIED_TO_DRIVE -> TransferProcessAction.EJECT_TRAY_LOAD.name();
            case LOAD_TRAY_EJECTED -> TransferProcessAction.PLACE_TO_DRIVE.name();
            case LOAD_PLACED -> TransferProcessAction.RETRACT_TRAY_LOAD.name();
            case LOAD_TRAY_RETRACTED -> TransferProcessAction.EXECUTE.name();
            case EXECUTED -> TransferProcessAction.EJECT_TRAY_RETURN.name();
            case RETURN_TRAY_EJECTED -> TransferProcessAction.PICK_FROM_DRIVE.name();
            case RETURN_PICKED -> TransferProcessAction.RETRACT_TRAY_RETURN.name();
            case RETURN_TRAY_RETRACTED -> TransferProcessAction.ROTATE_HOME.name();
            case HOME_ROTATED -> TransferProcessAction.OPEN_HOME.name();
            case HOME_OPENED -> TransferProcessAction.CARRY_HOME.name();
            case HOME_CARRIED -> TransferProcessAction.PLACE_HOME.name();
            case HOME_PLACED -> TransferProcessAction.CLOSE_HOME.name();
            case HOME_CLOSED -> TransferProcessAction.COMPLETE.name();
            default -> null;
        };
    }

    @Override
    public boolean isTerminal(String currentState) {
        return TransferProcessState.COMPLETED.name().equals(currentState);
    }

    @Override
    public boolean isCompletionAction(String action) {
        return TransferProcessAction.COMPLETE.name().equals(action);
    }

    @Override
    public boolean isCompensable(String action) {
        return COMPENSABLE.contains(action);
    }

    @Override
    public void execute(String action, ProcessContext context) {
        if (action == null) {
            return;
        }
        switch (TransferProcessAction.valueOf(action)) {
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

    private boolean isAny(String eventType, Class<?>... eventClasses) {
        for (Class<?> eventClass : eventClasses) {
            if (is(eventType, eventClass)) {
                return true;
            }
        }
        return false;
    }

    private TransferProcessState parseState(String state) {
        if (state == null) {
            return null;
        }
        try {
            return TransferProcessState.valueOf(state);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
