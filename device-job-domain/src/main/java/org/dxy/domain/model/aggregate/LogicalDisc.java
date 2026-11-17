package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.logicaldisc.LogicalDiscCompletedEvent;
import org.dxy.domain.event.logicaldisc.LogicalDiscSealedEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.LogicalDiscSpec;
import org.dxy.domain.model.vo.LogicalDiscStatus;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.StrategyId;

import java.time.LocalDateTime;

/**
 * 聚合根：逻辑盘。
 * <p>只维护容量、已用容量、文件数和状态；文件/文件块按需从仓储读取，避免单盘海量文件全部载入内存。</p>
 * <p>逻辑盘只保存策略引用和由其推导的容量规格，不保存任何策略配置快照；容量在创建时固化。
 * 状态只有接收中、已封盘、已完成三种，不感知刻录任务进度。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LogicalDisc extends Aggregate {

    /** 逻辑盘ID */
    private LogicalDiscId logicalDiscId;
    /** 创建规格：所属策略与逻辑容量；创建时一次性确定，之后不可变。对外通过委托 Getter 访问 */
    @Getter(AccessLevel.NONE)
    private LogicalDiscSpec spec;
    /** 已分配地址空间（字节）：每个文件块 allocatedSize 的累加值 */
    private long usedBytes;
    /** 已装入文件数 */
    private int fileCount;
    /** 生命周期状态：OPEN / SEALED / COMPLETED */
    private LogicalDiscStatus status;
    /** 当前安排的物理光盘（选盘后写入，可随重试更换） */
    private DiscId discId;

    /** 按创建规格创建逻辑盘：只记录策略引用和由型号推导出的容量。 */
    public static LogicalDisc open(LogicalDiscId logicalDiscId, LogicalDiscSpec spec) {
        if (logicalDiscId == null) {
            throw new IllegalArgumentException("逻辑盘ID不能为空");
        }
        if (spec == null) {
            throw new IllegalArgumentException("逻辑盘创建规格不能为空");
        }
        return LogicalDisc.builder()
                .logicalDiscId(logicalDiscId)
                .spec(spec)
                .usedBytes(0L)
                .fileCount(0)
                .status(LogicalDiscStatus.OPEN)
                .build();
    }

    public static LogicalDisc load(LogicalDiscId logicalDiscId, LogicalDiscSpec spec, long usedBytes,
                                   int fileCount, LogicalDiscStatus status, DiscId discId) {
        if (spec == null) {
            throw new IllegalArgumentException("逻辑盘创建规格不能为空");
        }
        if (usedBytes < 0 || usedBytes > spec.capacityBytes()) {
            throw new IllegalArgumentException("逻辑盘已用容量不合法: " + usedBytes);
        }
        return LogicalDisc.builder()
                .logicalDiscId(logicalDiscId)
                .spec(spec)
                .usedBytes(usedBytes)
                .fileCount(fileCount)
                .status(status)
                .discId(discId)
                .build();
    }

    /** 所属策略；历史逻辑盘可能为空。 */
    public StrategyId getStrategyId() {
        return spec != null ? spec.strategyId() : null;
    }

    /** 逻辑容量（字节）。 */
    public long getCapacityBytes() {
        return spec != null ? spec.capacityBytes() : 0L;
    }

    /** 当前可接收的剩余容量（字节）。 */
    public long getRemainingBytes() {
        return Math.max(0L, getCapacityBytes() - usedBytes);
    }

    public boolean hasStrategy() {
        return spec != null && spec.hasStrategy();
    }

    /**
     * 记录一次文件空间分配；{@code allocatedBytes} 是文件块按对齐规则占用后的地址空间。
     * 文件元数据由独立仓储保存，本聚合只维护自身容量和文件数；跨盘原子性由应用事务保证。
     */
    public void addFile(long fileSize, long allocatedBytes) {
        if (fileSize <= 0) {
            throw new IllegalArgumentException("文件大小必须大于0");
        }
        if (allocatedBytes < fileSize) {
            throw new IllegalArgumentException("分配空间不能小于文件大小");
        }
        if (status != LogicalDiscStatus.OPEN) {
            throw new DomainException("逻辑盘不在接收文件状态: " + status);
        }
        if (allocatedBytes > spec.capacityBytes() - usedBytes) {
            throw new DomainException("逻辑盘剩余容量不足: " + logicalDiscId.value());
        }
        if (fileCount == Integer.MAX_VALUE) {
            throw new DomainException("逻辑盘文件数超出上限");
        }
        usedBytes += allocatedBytes;
        fileCount++;
        if (usedBytes == spec.capacityBytes()) {
            seal();
        }
    }

    /**
     * 封盘：容量写满、放不下下一完整块或人工结束接收，数据冻结，等待刻录。
     * <p>重复调用不会重复发布事件。</p>
     */
    public void seal() {
        if (status != LogicalDiscStatus.OPEN) {
            return;
        }
        status = LogicalDiscStatus.SEALED;
        addEvent(LogicalDiscSealedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .capacityBytes(spec.capacityBytes())
                .usedBytes(usedBytes)
                .sealedTime(LocalDateTime.now())
                .build());
    }

    /**
     * 绑定本次刻录使用的物理光盘；重试时可以更换，但已完成逻辑盘不允许再改。
     */
    public void bindDisc(DiscId discId) {
        if (discId == null) {
            throw new IllegalArgumentException("物理光盘ID不能为空");
        }
        if (status == LogicalDiscStatus.COMPLETED) {
            throw new DomainException("已完成逻辑盘不能更换物理光盘: " + logicalDiscId.value());
        }
        this.discId = discId;
    }

    /**
     * 刻录完成：由 BURN 任务成功事件驱动，逻辑盘只记录最终结果。
     * <p>重复事件保持幂等。</p>
     */
    public void markCompleted() {
        if (status == LogicalDiscStatus.COMPLETED) {
            return;
        }
        if (status != LogicalDiscStatus.SEALED) {
            throw new DomainException("只有 SEALED 逻辑盘可以完成: " + status);
        }
        status = LogicalDiscStatus.COMPLETED;
        addEvent(LogicalDiscCompletedEvent.builder()
                .logicalDiscId(logicalDiscId)
                .completedTime(LocalDateTime.now())
                .build());
    }

    public boolean canAccept(long allocatedBytes) {
        return status == LogicalDiscStatus.OPEN
                && allocatedBytes > 0
                && allocatedBytes <= spec.capacityBytes() - usedBytes;
    }

    public boolean isOpen() {
        return status == LogicalDiscStatus.OPEN;
    }

    public boolean isTerminal() {
        return status == LogicalDiscStatus.COMPLETED;
    }
}
