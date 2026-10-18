package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.saga.SagaState;
import org.dxy.cases.saga.SagaStateRepository;
import org.dxy.cases.saga.SagaStatus;
import org.dxy.cases.saga.TransferStep;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.service.MovePlan;
import org.dxy.domain.service.MoveStep;
import org.dxy.infrastructure.dao.service.SagaStateService;
import org.dxy.type.constant.TaskType;
import org.dxy.type.po.SagaStatePO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Saga 状态仓储实现：saga_state 表 ↔ SagaState。
 */
@Repository
@RequiredArgsConstructor
public class SagaStateRepositoryImpl implements SagaStateRepository {

    private final SagaStateService service;

    @Override
    public void save(SagaState state) {
        SagaStatePO po = toPO(state);
        if (service.getById(po.getTaskId()) == null) {
            service.save(po);
        } else {
            service.updateById(po);
        }
    }

    @Override
    public SagaState load(TaskId taskId) {
        if (taskId == null) {
            return null;
        }
        SagaStatePO po = service.getById(taskId.value());
        return po == null ? null : toDomain(po);
    }

    @Override
    public void delete(TaskId taskId) {
        if (taskId != null) {
            service.removeById(taskId.value());
        }
    }

    @Override
    public List<SagaState> findRunning() {
        LambdaQueryWrapper<SagaStatePO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SagaStatePO::getStatus, SagaStatus.RUNNING.name());
        return service.list(wrapper).stream().map(this::toDomain).toList();
    }

    private SagaStatePO toPO(SagaState state) {
        MovePlan plan = state.getMovePlan();
        DriveId driveId = plan == null ? state.getDriveId()
                : (plan.getTargetDriveId() != null ? plan.getTargetDriveId() : plan.getSourceDriveId());
        DiscPosition source = plan != null ? plan.getSourceLocation() : state.getSourceLocation();
        DiscPosition target = plan != null ? plan.getTargetLocation() : state.getHomeLocation();
        return SagaStatePO.builder()
                .taskId(state.getTaskId().value())
                .taskType(state.getTaskType() != null ? state.getTaskType().name() : null)
                .deviceId(state.getDeviceId() != null ? state.getDeviceId().value() : null)
                .robotId(state.getRobotId() != null ? state.getRobotId().value() : null)
                .discId(state.getDiscId() != null ? state.getDiscId().value() : null)
                .driveId(driveId != null ? driveId.value() : null)
                .sourceLocation(pos(source))
                .targetLocation(pos(target))
                .planKind(plan != null ? plan.getKind().name() : null)
                .planSteps(plan != null ? plan.getSteps().stream().map(Enum::name).collect(Collectors.joining(",")) : null)
                .nextStep(state.getNextStep() != null ? state.getNextStep().name() : null)
                .inFlightStep(state.getInFlightStep() != null ? state.getInFlightStep().name() : null)
                .transferStep(state.getStep() != null ? state.getStep().name() : null)
                .status(state.getStatus() != null ? state.getStatus().name() : SagaStatus.RUNNING.name())
                .retryCount(state.getRetryCount())
                .lastError(state.getLastError())
                .updateTime(LocalDateTime.now())
                .build();
    }

    private SagaState toDomain(SagaStatePO po) {
        MovePlan plan = restorePlan(po);
        return SagaState.builder()
                .taskId(TaskId.builder().value(po.getTaskId()).build())
                .taskType(po.getTaskType() != null ? TaskType.valueOf(po.getTaskType()) : null)
                .deviceId(po.getDeviceId() != null ? DeviceId.builder().value(po.getDeviceId()).build() : null)
                .robotId(po.getRobotId() != null ? RobotId.builder().value(po.getRobotId()).build() : null)
                .discId(po.getDiscId() != null ? DiscId.builder().value(po.getDiscId()).build() : null)
                .driveId(po.getDriveId() != null ? DriveId.builder().value(po.getDriveId()).build() : null)
                .sourceLocation(parsePos(po.getSourceLocation()))
                .homeLocation(parsePos(po.getTargetLocation()))
                .step(po.getTransferStep() != null ? TransferStep.valueOf(po.getTransferStep()) : null)
                .movePlan(plan)
                .nextStep(po.getNextStep() != null ? MoveStep.valueOf(po.getNextStep()) : null)
                .inFlightStep(po.getInFlightStep() != null ? MoveStep.valueOf(po.getInFlightStep()) : null)
                .status(po.getStatus() != null ? SagaStatus.valueOf(po.getStatus()) : SagaStatus.RUNNING)
                .retryCount(po.getRetryCount() != null ? po.getRetryCount() : 0)
                .lastError(po.getLastError())
                .build();
    }

    private MovePlan restorePlan(SagaStatePO po) {
        if (po.getPlanKind() == null || po.getPlanSteps() == null || po.getPlanSteps().isBlank()) {
            return null;
        }
        List<MoveStep> steps = Arrays.stream(po.getPlanSteps().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(MoveStep::valueOf)
                .toList();
        MovePlan.Kind kind = MovePlan.Kind.valueOf(po.getPlanKind());
        DriveId driveId = po.getDriveId() != null ? DriveId.builder().value(po.getDriveId()).build() : null;
        MovePlan plan = MovePlan.of(kind,
                parsePos(po.getSourceLocation()),
                parsePos(po.getTargetLocation()),
                kind == MovePlan.Kind.RETURN ? driveId : null,
                kind == MovePlan.Kind.LOAD ? driveId : null,
                steps);
        if (po.getNextStep() != null) {
            MoveStep next = MoveStep.valueOf(po.getNextStep());
            while (!plan.isDone() && plan.current() != next) {
                plan.advance();
            }
        }
        return plan;
    }

    private String pos(DiscPosition position) {
        if (position == null) {
            return null;
        }
        return position.column() + "," + position.layer() + ","
                + position.slot() + "," + position.discIndex();
    }

    private DiscPosition parsePos(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String[] parts = value.split(",");
        if (parts.length != 4) {
            return null;
        }
        return DiscPosition.builder()
                .column(Integer.parseInt(parts[0].trim()))
                .layer(Integer.parseInt(parts[1].trim()))
                .slot(Integer.parseInt(parts[2].trim()))
                .discIndex(Integer.parseInt(parts[3].trim()))
                .build();
    }
}
