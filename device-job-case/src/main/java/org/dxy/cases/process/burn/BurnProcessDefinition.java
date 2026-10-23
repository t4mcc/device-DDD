package org.dxy.cases.process.burn;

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
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

/** BURN 独立流程定义：装载 → 刻录 → 归还。 */
@Component
@RequiredArgsConstructor
public class BurnProcessDefinition implements ProcessDefinition {

    private static final String KEY = "BURN";

    private final BurnProcessActions actions;

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Set<TaskType> taskTypes() {
        return Set.of(TaskType.BURN);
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
        return BurnProcessAction.OPEN_SOURCE.name().equals(action)
                || BurnProcessAction.CLOSE_SOURCE.name().equals(action)
                || BurnProcessAction.EJECT_TRAY_LOAD.name().equals(action)
                || BurnProcessAction.EJECT_TRAY_RETURN.name().equals(action);
    }

    @Override
    public String initialState() {
        return BurnProcessState.CREATED.name();
    }

    @Override
    public String nextState(String currentState, String eventType) {
        BurnProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> is(eventType, DeviceLockAcquiredEvent.class) ? BurnProcessState.LOCKED.name() : null;
            case LOCKED -> is(eventType, DiscBoundEvent.class) ? BurnProcessState.BOUND.name() : null;
            case BOUND -> is(eventType, DriveReservedEvent.class) ? BurnProcessState.RESERVED.name() : null;
            case RESERVED -> is(eventType, DrumRotatedEvent.class) ? BurnProcessState.SOURCE_ROTATED.name() : null;
            case SOURCE_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? BurnProcessState.SOURCE_OPENED.name() : null;
            case SOURCE_OPENED -> is(eventType, DiscPickedEvent.class) ? BurnProcessState.SOURCE_PICKED.name() : null;
            case SOURCE_PICKED -> is(eventType, MagazineClosedEvent.class) ? BurnProcessState.SOURCE_CLOSED.name() : null;
            case SOURCE_CLOSED -> is(eventType, DiscMovedEvent.class) ? BurnProcessState.CARRIED_TO_DRIVE.name() : null;
            case CARRIED_TO_DRIVE -> is(eventType, TrayEjectedEvent.class) ? BurnProcessState.LOAD_TRAY_EJECTED.name() : null;
            case LOAD_TRAY_EJECTED -> is(eventType, DiscPlacedEvent.class) ? BurnProcessState.LOAD_PLACED.name() : null;
            case LOAD_PLACED -> is(eventType, TrayRetractedEvent.class) ? BurnProcessState.LOAD_TRAY_RETRACTED.name() : null;
            case LOAD_TRAY_RETRACTED -> is(eventType, BurnCompletedEvent.class) ? BurnProcessState.EXECUTED.name() : null;
            case EXECUTED -> is(eventType, TrayEjectedEvent.class) ? BurnProcessState.RETURN_TRAY_EJECTED.name() : null;
            case RETURN_TRAY_EJECTED -> is(eventType, DiscPickedEvent.class) ? BurnProcessState.RETURN_PICKED.name() : null;
            case RETURN_PICKED -> is(eventType, TrayRetractedEvent.class) ? BurnProcessState.RETURN_TRAY_RETRACTED.name() : null;
            case RETURN_TRAY_RETRACTED -> is(eventType, DrumRotatedEvent.class) ? BurnProcessState.HOME_ROTATED.name() : null;
            case HOME_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? BurnProcessState.HOME_OPENED.name() : null;
            case HOME_OPENED -> is(eventType, DiscMovedEvent.class) ? BurnProcessState.HOME_CARRIED.name() : null;
            case HOME_CARRIED -> is(eventType, DiscPlacedEvent.class) ? BurnProcessState.HOME_PLACED.name() : null;
            case HOME_PLACED -> is(eventType, MagazineClosedEvent.class) ? BurnProcessState.HOME_CLOSED.name() : null;
            default -> null;
        };
    }

    @Override
    public String actionFor(String currentState, ProcessContext context) {
        BurnProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> BurnProcessAction.ACQUIRE_LOCK.name();
            case LOCKED -> BurnProcessAction.BIND_DISC.name();
            case BOUND -> BurnProcessAction.RESERVE_DRIVE.name();
            case RESERVED -> BurnProcessAction.ROTATE_SOURCE.name();
            case SOURCE_ROTATED -> BurnProcessAction.OPEN_SOURCE.name();
            case SOURCE_OPENED -> BurnProcessAction.PICK_DISC.name();
            case SOURCE_PICKED -> BurnProcessAction.CLOSE_SOURCE.name();
            case SOURCE_CLOSED -> BurnProcessAction.CARRY_TO_DRIVE.name();
            case CARRIED_TO_DRIVE -> BurnProcessAction.EJECT_TRAY_LOAD.name();
            case LOAD_TRAY_EJECTED -> BurnProcessAction.PLACE_TO_DRIVE.name();
            case LOAD_PLACED -> BurnProcessAction.RETRACT_TRAY_LOAD.name();
            case LOAD_TRAY_RETRACTED -> BurnProcessAction.EXECUTE.name();
            case EXECUTED -> BurnProcessAction.EJECT_TRAY_RETURN.name();
            case RETURN_TRAY_EJECTED -> BurnProcessAction.PICK_FROM_DRIVE.name();
            case RETURN_PICKED -> BurnProcessAction.RETRACT_TRAY_RETURN.name();
            case RETURN_TRAY_RETRACTED -> BurnProcessAction.ROTATE_HOME.name();
            case HOME_ROTATED -> BurnProcessAction.OPEN_HOME.name();
            case HOME_OPENED -> BurnProcessAction.CARRY_HOME.name();
            case HOME_CARRIED -> BurnProcessAction.PLACE_HOME.name();
            case HOME_PLACED -> BurnProcessAction.CLOSE_HOME.name();
            case HOME_CLOSED -> BurnProcessAction.COMPLETE.name();
            default -> null;
        };
    }

    @Override
    public boolean isTerminal(String currentState) {
        return BurnProcessState.COMPLETED.name().equals(currentState);
    }

    @Override
    public boolean isCompletionAction(String action) {
        return BurnProcessAction.COMPLETE.name().equals(action);
    }

    @Override
    public void execute(String action, ProcessContext context) {
        if (action == null) {
            return;
        }
        switch (BurnProcessAction.valueOf(action)) {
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

    private BurnProcessState parseState(String state) {
        if (state == null) {
            return null;
        }
        try {
            return BurnProcessState.valueOf(state);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
