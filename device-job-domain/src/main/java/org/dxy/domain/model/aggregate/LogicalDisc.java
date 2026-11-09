package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.logicaldisc.LogicalDiscBurnFailedEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscBurnStartedEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscBurnedEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscFullEvent;
import org.dxy.domain.model.vo.BurnMode;
import org.dxy.domain.model.vo.CleanMode;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;
import org.dxy.domain.model.vo.id.TaskId;

import java.time.LocalDateTime;

/**
 * 聚合根：逻辑盘。
 * <p>只维护容量、已用容量、文件数和状态；文件/文件块按需从仓储读取，避免单盘海量文件全部载入内存。</p>
 * <p>策略快照只保存执行配置（设备、型号、模式、容量），不保存盘匣绑定；
 * 执行选盘时通过 {@code strategyId} 读取策略当前的盘匣集合。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LogicalDisc extends Aggregate {

    /** 逻辑盘ID */
    private LogicalDiscId logicalDiscId;
    /** 创建时关联的策略ID；历史逻辑盘为空。执行时用它读取策略当前盘匣绑定 */
    private StrategyId strategyId;
    /** 策略快照：设备（创建时固定，后续策略修改不影响本逻辑盘） */
    private DeviceId deviceId;
    /** 策略快照：光盘型号（决定选盘型号和容量） */
    private DiscModel discModel;
    /** 策略快照：刻录模式（MANUAL / ON_FULL / SCHEDULED） */
    private BurnMode burnMode;
    /** 策略快照：清理模式（MANUAL / AFTER_BURN / SCHEDULED） */
    private CleanMode cleanMode;
    /** 策略快照：回迁还盘模式（RETURN_DISC / KEEP_DISC） */
    private MigrateReturnMode migrateReturnMode;
    /** 逻辑容量（字节），由策略快照型号的 usableCapacity 推导 */
    private long capacityBytes;
    /** 已分配地址空间（字节，文件块按 64KB 对齐后累加） */
    private long usedBytes;
    /** 已装入文件数 */
    private int fileCount;
    /** 生命周期状态 */
    private LogicalDiscStatus status;
    /** 绑定的物理光盘（选盘后写入） */
    private DiscId discId;
    /** 对应的刻录任务 */
    private TaskId burnTaskId;
    /** 失败错误码 */
    private String errorCode;
    /** 失败原因 */
    private String errorReason;

    public static LogicalDisc open(LogicalDiscId logicalDiscId, long capacityBytes) {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (capacityBytes <= 0) {
            throw new IllegalArgumentException("逻辑盘容量必须大于0");
        }
        return LogicalDisc.builder()
                .logicalDiscId(logicalDiscId)
                .capacityBytes(capacityBytes)
                .usedBytes(0L)
                .fileCount(0)
                .status(LogicalDiscStatus.OPEN)
                .build();
    }

    /** 按策略创建逻辑盘，并快照策略关键字段。 */
    public static LogicalDisc openWithStrategy(LogicalDiscId logicalDiscId, OperationStrategy strategy) {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (strategy == null) {
            throw new IllegalArgumentException("逻辑盘必须绑定策略");
        }
        return LogicalDisc.builder()
                .logicalDiscId(logicalDiscId)
                .strategyId(strategy.getStrategyId())
                .deviceId(strategy.getDeviceId())
                .discModel(strategy.getDiscModel())
                .burnMode(strategy.getBurnMode())
                .cleanMode(strategy.getCleanMode())
                .migrateReturnMode(strategy.getMigrateReturnMode())
                .capacityBytes(strategy.targetCapacityBytes())
                .usedBytes(0L)
                .fileCount(0)
                .status(LogicalDiscStatus.OPEN)
                .build();
    }

    public static LogicalDisc load(LogicalDiscId logicalDiscId, long capacityBytes, long usedBytes,
                                   int fileCount, LogicalDiscStatus status, DiscId discId,
                                   TaskId burnTaskId, String errorCode, String errorReason,
                                   StrategyId strategyId, DeviceId deviceId,
                                   DiscModel discModel, BurnMode burnMode, CleanMode cleanMode,
                                   MigrateReturnMode migrateReturnMode) {
        return LogicalDisc.builder()
                .logicalDiscId(logicalDiscId)
                .capacityBytes(capacityBytes)
                .usedBytes(usedBytes)
                .fileCount(fileCount)
                .status(status)
                .discId(discId)
                .burnTaskId(burnTaskId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .strategyId(strategyId)
                .deviceId(deviceId)
                .discModel(discModel)
                .burnMode(burnMode)
                .cleanMode(cleanMode)
                .migrateReturnMode(migrateReturnMode)
                .build();
    }

    public boolean hasStrategy() {
        return strategyId != null;
    }

    /**
     * 追加一个文件；{@code allocatedBytes} 是文件块按对齐规则占用后的地址空间。
     * 文件元数据由独立仓储保存，聚合只维护容量和文件数；容量刚好用完时自动封盘。
     */
    public void addFile(long fileSize, long allocatedBytes) {
        if (fileSize <= 0) {
            throw new IllegalArgumentException("文件大小必须大于0");
        }
        if (allocatedBytes < fileSize) {
            throw new IllegalArgumentException("分配空间不能小于文件大小");
        }
        if (status != LogicalDiscStatus.OPEN) {
            throw new IllegalStateException("逻辑盘不在接收文件状态: " + status);
        }
        if (allocatedBytes > capacityBytes - usedBytes) {
            throw new IllegalStateException("逻辑盘剩余容量不足: " + logicalDiscId.value());
        }
        if (fileCount == Integer.MAX_VALUE) {
            throw new IllegalStateException("逻辑盘文件数超出上限");
        }
        usedBytes += allocatedBytes;
        fileCount++;
        if (usedBytes == capacityBytes) {
            seal();
        }
    }

    /**
     * 封盘；重复调用不会重复发布事件。
     */
    public void seal() {
        if (status != LogicalDiscStatus.OPEN) {
            return;
        }
        status = LogicalDiscStatus.FULL;
        addEvent(LogicalDiscFullEvent.builder()
                .logicalDiscId(logicalDiscId)
                .capacityBytes(capacityBytes)
                .usedBytes(usedBytes)
                .sealedTime(LocalDateTime.now())
                .build());
    }

    /**
     * 绑定物理盘，进入刻录中；光驱属于 BURN 任务，不进入逻辑盘状态。
     */
    public void markBurning(DiscId discId, TaskId taskId) {
        if (status == LogicalDiscStatus.BURNING && taskId != null && taskId.equals(burnTaskId)) {
            return;
        }
        if (status != LogicalDiscStatus.FULL) {
            throw new IllegalStateException("只有 FULL 逻辑盘可以创建刻录任务: " + status);
        }
        this.discId = discId;
        this.burnTaskId = taskId;
        this.status = LogicalDiscStatus.BURNING;
        addEvent(LogicalDiscBurnStartedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .discId(discId)
                .taskId(taskId)
                .build());
    }

    /**
     * 刻录成功；重复事件保持幂等。
     */
    public void markBurned() {
        if (status != LogicalDiscStatus.BURNING) {
            return;
        }
        status = LogicalDiscStatus.BURNED;
        addEvent(LogicalDiscBurnedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .taskId(burnTaskId)
                .build());
    }

    /**
     * 刻录失败或取消；重复事件保持幂等。
     */
    public void markBurnFailed(String errorCode, String errorReason) {
        if (status != LogicalDiscStatus.BURNING) {
            return;
        }
        this.status = LogicalDiscStatus.BURN_FAILED;
        this.errorCode = errorCode;
        this.errorReason = errorReason;
        addEvent(LogicalDiscBurnFailedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .taskId(burnTaskId)
                .errorCode(errorCode)
                .errorReason(errorReason)
                .build());
    }

    public boolean canAccept(long allocatedBytes) {
        return status == LogicalDiscStatus.OPEN
                && allocatedBytes > 0
                && allocatedBytes <= capacityBytes - usedBytes;
    }

    public boolean isOpen() {
        return status == LogicalDiscStatus.OPEN;
    }

    public boolean isTerminal() {
        return status == LogicalDiscStatus.BURNED || status == LogicalDiscStatus.BURN_FAILED;
    }
}
