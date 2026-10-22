package org.dxy.cases.process.move;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessAction;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessDefinition;
import org.dxy.cases.process.ProcessStartContext;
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
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

/**
 * MOVE（装盘）流程定义：显式状态机 + 动作映射。
 */
@Component
@RequiredArgsConstructor
public class MoveProcessDefinition implements ProcessDefinition {

    private static final String KEY = "MOVE";

    private static final Set<String> COMPENSABLE = Set.of(
            MoveProcessAction.OPEN_SOURCE.name(),
            MoveProcessAction.PICK_DISC.name(),
            MoveProcessAction.CARRY_TO_TARGET.name(),
            MoveProcessAction.EJECT_TRAY.name(),
            MoveProcessAction.PLACE_DISC.name()
    );

    private final MoveProcessActions actions;
    private final DeviceRepository deviceRepository;

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public Set<TaskType> taskTypes() {
        return Set.of(TaskType.MOVE);
    }

    @Override
    public Duration timeout() {
        return Duration.ofMinutes(10);
    }

    @Override
    public int maxRetries() {
        return 1;
    }

    @Override
    public boolean isRetryable(String action) {
        return MoveProcessAction.OPEN_SOURCE.name().equals(action)
                || MoveProcessAction.CLOSE_SOURCE.name().equals(action)
                || MoveProcessAction.EJECT_TRAY.name().equals(action)
                || MoveProcessAction.RETRACT_TRAY.name().equals(action);
    }

    @Override
    public String initialState() {
        return MoveProcessState.CREATED.name();
    }

    @Override
    public String nextState(String currentState, String eventType) {
        MoveProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> is(eventType, DeviceLockAcquiredEvent.class) ? MoveProcessState.LOCKED.name() : null;
            case LOCKED -> is(eventType, DiscBoundEvent.class) ? MoveProcessState.BOUND.name() : null;
            case BOUND -> {
                if (is(eventType, DrumRotatedEvent.class)) {
                    yield MoveProcessState.ROTATED.name();
                }
                // 源列已对准：跳过旋转，直接响应盘匣打开
                yield is(eventType, MagazineOpenedEvent.class) ? MoveProcessState.SOURCE_OPENED.name() : null;
            }
            case ROTATED -> is(eventType, MagazineOpenedEvent.class) ? MoveProcessState.SOURCE_OPENED.name() : null;
            case SOURCE_OPENED -> is(eventType, DiscPickedEvent.class) ? MoveProcessState.PICKED.name() : null;
            case PICKED -> is(eventType, MagazineClosedEvent.class) ? MoveProcessState.SOURCE_CLOSED.name() : null;
            case SOURCE_CLOSED -> is(eventType, DiscMovedEvent.class) ? MoveProcessState.CARRIED.name() : null;
            case CARRIED -> is(eventType, TrayEjectedEvent.class) ? MoveProcessState.TRAY_EJECTED.name() : null;
            case TRAY_EJECTED -> is(eventType, DiscPlacedEvent.class) ? MoveProcessState.PLACED.name() : null;
            case PLACED -> is(eventType, TrayRetractedEvent.class) ? MoveProcessState.TRAY_RETRACTED.name() : null;
            default -> null;
        };
    }

    @Override
    public String actionFor(String currentState, ProcessContext context) {
        MoveProcessState state = parseState(currentState);
        if (state == null) {
            return null;
        }
        return switch (state) {
            case CREATED -> MoveProcessAction.ACQUIRE_LOCK.name();
            case LOCKED -> MoveProcessAction.BIND_DISC.name();
            case BOUND -> aligned(context)
                    ? MoveProcessAction.OPEN_SOURCE.name()
                    : MoveProcessAction.ROTATE_TO_SOURCE.name();
            case ROTATED -> MoveProcessAction.OPEN_SOURCE.name();
            case SOURCE_OPENED -> MoveProcessAction.PICK_DISC.name();
            case PICKED -> MoveProcessAction.CLOSE_SOURCE.name();
            case SOURCE_CLOSED -> MoveProcessAction.CARRY_TO_TARGET.name();
            case CARRIED -> MoveProcessAction.EJECT_TRAY.name();
            case TRAY_EJECTED -> MoveProcessAction.PLACE_DISC.name();
            case PLACED -> MoveProcessAction.RETRACT_TRAY.name();
            case TRAY_RETRACTED -> MoveProcessAction.COMPLETE.name();
            default -> null;
        };
    }

    @Override
    public boolean isTerminal(String currentState) {
        MoveProcessState state = parseState(currentState);
        return state == MoveProcessState.COMPLETED
                || state == MoveProcessState.FAILED
                || state == MoveProcessState.MANUAL_REQUIRED;
    }

    @Override
    public boolean isCompletionAction(String action) {
        return MoveProcessAction.COMPLETE.name().equals(action);
    }

    @Override
    public boolean isCompensable(String action) {
        return COMPENSABLE.contains(action);
    }

    @Override
    public void validate(ProcessStartContext context) {
        actions.validate(context);
    }

    @Override
    public void execute(String action, ProcessContext context) {
        if (action == null) {
            return;
        }
        switch (MoveProcessAction.valueOf(action)) {
            case ACQUIRE_LOCK -> actions.acquireLock(context);
            case BIND_DISC -> actions.bindDisc(context);
            case ROTATE_TO_SOURCE -> actions.rotateToSource(context);
            case OPEN_SOURCE -> actions.openSource(context);
            case PICK_DISC -> actions.pickDisc(context);
            case CLOSE_SOURCE -> actions.closeSource(context);
            case CARRY_TO_TARGET -> actions.carryToTarget(context);
            case EJECT_TRAY -> actions.ejectTray(context);
            case PLACE_DISC -> actions.placeDisc(context);
            case RETRACT_TRAY -> actions.retractTray(context);
            case COMPLETE -> actions.complete(context);
        }
    }

    private boolean aligned(ProcessContext context) {
        Device device = deviceRepository.load(context.deviceId());
        return device != null && context.sourceLocation() != null
                && device.isAlignedTo(context.sourceLocation().column());
    }

    private boolean is(String eventType, Class<?> eventClass) {
        return eventClass.getSimpleName().equals(eventType);
    }

    private MoveProcessState parseState(String state) {
        if (state == null) {
            return null;
        }
        try {
            return MoveProcessState.valueOf(state);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
