package org.dxy.cases.process.migrate;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessDefinition;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.event.disc.DiscBoundEvent;
import org.dxy.domain.event.drive.DriveReservedEvent;
import org.dxy.domain.event.drive.TrayEjectedEvent;
import org.dxy.domain.event.drive.TrayRetractedEvent;
import org.dxy.domain.event.exec.MigrationCompletedEvent;
import org.dxy.domain.event.magazine.MagazineClosedEvent;
import org.dxy.domain.event.magazine.MagazineOpenedEvent;
import org.dxy.domain.event.robot.DiscMovedEvent;
import org.dxy.domain.event.robot.DiscPickedEvent;
import org.dxy.domain.event.robot.DiscPlacedEvent;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

/** MIGRATE 独立流程定义：装载 → 回迁 → 归还。 */
@Component
@RequiredArgsConstructor
public class MigrateProcessDefinition implements ProcessDefinition {

    private static final String KEY = "MIGRATE";

    private final MigrateProcessActions actions;

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Set<TaskType> taskTypes() {
        return Set.of(TaskType.MIGRATE);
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
        return MigrateProcessAction.OPEN_SOURCE.name().equals(action)
                || MigrateProcessAction.CLOSE_SOURCE.name().equals(action)
                || MigrateProcessAction.EJECT_TRAY_LOAD.name().equals(action)
                || MigrateProcessAction.EJECT_TRAY_RETURN.name().equals(action);
    }

    @Override
    public String initialState() {
        return MigrateProcessState.LOCKED.name();
    }

    @Override
    public String nextState(String currentState, String eventType) {
        MigrateProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case LOCKED -> is(eventType, DiscBoundEvent.class) ? MigrateProcessState.BOUND.name() : null;
            case BOUND -> is(eventType, DriveReservedEvent.class) ? MigrateProcessState.RESERVED.name() : null;
            case RESERVED -> is(eventType, DrumRotatedEvent.class) ? MigrateProcessState.SOURCE_ROTATED.name()
                    : is(eventType, MigrationCompletedEvent.class) ? MigrateProcessState.EXECUTED.name() : null;
            case SOURCE_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? MigrateProcessState.SOURCE_OPENED.name() : null;
            case SOURCE_OPENED -> is(eventType, DiscPickedEvent.class) ? MigrateProcessState.SOURCE_PICKED.name() : null;
            case SOURCE_PICKED -> is(eventType, MagazineClosedEvent.class) ? MigrateProcessState.SOURCE_CLOSED.name() : null;
            case SOURCE_CLOSED -> is(eventType, DiscMovedEvent.class) ? MigrateProcessState.CARRIED_TO_DRIVE.name() : null;
            case CARRIED_TO_DRIVE -> is(eventType, TrayEjectedEvent.class) ? MigrateProcessState.LOAD_TRAY_EJECTED.name() : null;
            case LOAD_TRAY_EJECTED -> is(eventType, DiscPlacedEvent.class) ? MigrateProcessState.LOAD_PLACED.name() : null;
            case LOAD_PLACED -> is(eventType, TrayRetractedEvent.class) ? MigrateProcessState.LOAD_TRAY_RETRACTED.name() : null;
            case LOAD_TRAY_RETRACTED -> is(eventType, MigrationCompletedEvent.class) ? MigrateProcessState.EXECUTED.name() : null;
            case EXECUTED -> is(eventType, TrayEjectedEvent.class) ? MigrateProcessState.RETURN_TRAY_EJECTED.name() : null;
            case RETURN_TRAY_EJECTED -> is(eventType, DiscPickedEvent.class) ? MigrateProcessState.RETURN_PICKED.name() : null;
            case RETURN_PICKED -> is(eventType, TrayRetractedEvent.class) ? MigrateProcessState.RETURN_TRAY_RETRACTED.name() : null;
            case RETURN_TRAY_RETRACTED -> is(eventType, DrumRotatedEvent.class) ? MigrateProcessState.HOME_ROTATED.name() : null;
            case HOME_ROTATED -> is(eventType, MagazineOpenedEvent.class) ? MigrateProcessState.HOME_OPENED.name() : null;
            case HOME_OPENED -> is(eventType, DiscMovedEvent.class) ? MigrateProcessState.HOME_CARRIED.name() : null;
            case HOME_CARRIED -> is(eventType, DiscPlacedEvent.class) ? MigrateProcessState.HOME_PLACED.name() : null;
            case HOME_PLACED -> is(eventType, MagazineClosedEvent.class) ? MigrateProcessState.HOME_CLOSED.name() : null;
            default -> null;
        };
    }

    @Override
    public String actionFor(String currentState, ProcessContext context) {
        MigrateProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case LOCKED -> MigrateProcessAction.BIND_DISC.name();
            case BOUND -> MigrateProcessAction.RESERVE_DRIVE.name();
            case RESERVED -> context.discAlreadyInDrive()
                    ? MigrateProcessAction.EXECUTE.name() : MigrateProcessAction.ROTATE_SOURCE.name();
            case SOURCE_ROTATED -> MigrateProcessAction.OPEN_SOURCE.name();
            case SOURCE_OPENED -> MigrateProcessAction.PICK_DISC.name();
            case SOURCE_PICKED -> MigrateProcessAction.CLOSE_SOURCE.name();
            case SOURCE_CLOSED -> MigrateProcessAction.CARRY_TO_DRIVE.name();
            case CARRIED_TO_DRIVE -> MigrateProcessAction.EJECT_TRAY_LOAD.name();
            case LOAD_TRAY_EJECTED -> MigrateProcessAction.PLACE_TO_DRIVE.name();
            case LOAD_PLACED -> MigrateProcessAction.RETRACT_TRAY_LOAD.name();
            case LOAD_TRAY_RETRACTED -> MigrateProcessAction.EXECUTE.name();
            case EXECUTED -> context.migrateReturnMode() == MigrateReturnMode.KEEP_DISC
                    ? MigrateProcessAction.COMPLETE.name() : MigrateProcessAction.EJECT_TRAY_RETURN.name();
            case RETURN_TRAY_EJECTED -> MigrateProcessAction.PICK_FROM_DRIVE.name();
            case RETURN_PICKED -> MigrateProcessAction.RETRACT_TRAY_RETURN.name();
            case RETURN_TRAY_RETRACTED -> MigrateProcessAction.ROTATE_HOME.name();
            case HOME_ROTATED -> MigrateProcessAction.OPEN_HOME.name();
            case HOME_OPENED -> MigrateProcessAction.CARRY_HOME.name();
            case HOME_CARRIED -> MigrateProcessAction.PLACE_HOME.name();
            case HOME_PLACED -> MigrateProcessAction.CLOSE_HOME.name();
            case HOME_CLOSED -> MigrateProcessAction.COMPLETE.name();
            default -> null;
        };
    }

    @Override
    public boolean isTerminal(String currentState) {
        return MigrateProcessState.COMPLETED.name().equals(currentState);
    }

    @Override
    public boolean isCompletionAction(String action) {
        return MigrateProcessAction.COMPLETE.name().equals(action);
    }

    @Override
    public void execute(String action, ProcessContext context) {
        if (action == null) {
            return;
        }
        switch (MigrateProcessAction.valueOf(action)) {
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

    private MigrateProcessState parseState(String state) {
        if (state == null) {
            return null;
        }
        try {
            return MigrateProcessState.valueOf(state);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
