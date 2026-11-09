package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.event.device.DeviceActivatedEvent;
import org.dxy.domain.event.device.DeviceDeactivatedEvent;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.event.device.DeviceRegisteredEvent;
import org.dxy.domain.event.device.DeviceStatusChangedEvent;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.model.vo.DeviceStatus;
import org.dxy.domain.model.vo.LocationType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聚合根：滚筒设备（转筒、机械手、激活状态）。
 * <p>转筒 {@link Drum} 与机械手 {@link RobotArm} 都是设备内部机构（1:1），建模为子实体；
 * 子实体只改自身状态并返回领域事件，由本聚合根统一发布。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Device extends Aggregate {

    /** 设备ID */
    private DeviceId deviceId;
    /** PLC 通信地址（IP） */
    private String ip;
    /** PLC 通信端口 */
    private Integer port;
    /** 设备型号（注册时由 PLC 上报，决定转筒几何与光驱数量） */
    private DeviceModel model;
    /** 设备运行状态：在线/离线/故障 */
    private DeviceStatus status;
    /** 是否已激活（不变式：未激活不能下发任务；拦截由应用/调度入口负责） */
    private boolean activated;
    /** 转筒子实体（几何结构 + 旋转运行态） */
    private Drum drum;
    /** 机械手子实体（设备固定配一个机械手） */
    private RobotArm robot;

    /**
     * 新建设备：按 PLC 上报的型号建立默认转筒与机械手，并记录设备创建事件。
     *
     * @param deviceId 设备ID
     * @param ip       PLC 通信地址
     * @param port     PLC 通信端口
     * @param model    设备型号，决定转筒几何与光驱数量
     * @return 未激活的新设备
     */
    public static Device create(DeviceId deviceId, String ip, Integer port, DeviceModel model) {
        Drum drum = model != null ? model.drum() : Drum.standard();
        Device device = Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(DeviceStatus.ONLINE)
                .activated(false)
                .drum(drum)
                .robot(RobotArm.create())
                .build();
        device.addEvent(DeviceRegisteredEvent.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .build());
        return device;
    }

    /**
     * 从持久化状态还原设备，不生成领域事件。
     *
     * @param deviceId  设备ID
     * @param ip        PLC 通信地址
     * @param port      PLC 通信端口
     * @param model     设备型号
     * @param status    设备运行状态
     * @param activated 是否已激活
     * @param drum      转筒状态，为空时使用默认转筒
     * @param robot     机械手状态，为空时使用空闲机械手
     * @return 还原后的设备
     */
    public static Device load(DeviceId deviceId, String ip, Integer port, DeviceModel model, DeviceStatus status,
                              boolean activated, Drum drum, RobotArm robot) {
        return Device.builder()
                .deviceId(deviceId)
                .ip(ip)
                .port(port)
                .model(model)
                .status(status)
                .activated(activated)
                .drum(drum != null ? drum : Drum.standard())
                .robot(robot != null ? robot : RobotArm.create())
                .build();
    }

    /** 激活设备（幂等）。 */
    public void activate() {
        if (!activated) {
            this.activated = true;
            addEvent(DeviceActivatedEvent.builder()
                    .deviceId(deviceId)
                    .activatedTime(LocalDateTime.now())
                    .build());
        }
    }

    /** 停用设备（幂等）。 */
    public void deactivate() {
        if (activated) {
            this.activated = false;
            addEvent(DeviceDeactivatedEvent.builder()
                    .deviceId(deviceId)
                    .deactivatedTime(LocalDateTime.now())
                    .build());
        }
    }

    /**
     * 该设备当前是否允许接收新任务（聚合自身不变式）。
     * <p>当前判据：已激活；后续运行模式、互锁、故障、执行权锁等
     * 只依赖本聚合的条件都应收敛到这里，而不是外置成领域服务。</p>
     */
    public boolean canDispatch() {
        return activated;
    }

    /** 当前机械手携带的光盘；空手返回 null。 */
    public DiscId getCarriedDiscId() {
        return robot != null ? robot.getCarryingDiscId() : null;
    }

    /** 取机械手携带的光盘；空手时拒绝。 */
    public DiscId requireCarriedDiscId() {
        DiscId discId = getCarriedDiscId();
        if (discId == null) {
            throw new DomainException("机械手未携带光盘");
        }
        return discId;
    }

    /**
     * 变更设备运行状态，并记录状态变更事件。
     *
     * @param newStatus 新运行状态
     */
    public void changeStatus(DeviceStatus newStatus) {
        DeviceStatus oldStatus = this.status;
        this.status = newStatus;
        addEvent(DeviceStatusChangedEvent.builder()
                .deviceId(deviceId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .build());
    }

    /**
     * 转筒旋转：把目标列转到对准机械手的位置。
     * <p>前置：机械手处于安全高度、持设备执行权（由 Saga 保证）。</p>
     */
    public void rotateDrum(TaskId taskId, Integer targetColumn) {
        addEvent(drum.rotateTo(deviceId, taskId, targetColumn));
    }

    /**
     * 校验转筒旋转目标，不改变转筒状态。
     *
     * @param targetColumn 目标列（1 基）
     * @return 校验通过的目标列
     */
    public Integer resolveDrumColumn(Integer targetColumn) {
        drum.validateRotation(targetColumn);
        return targetColumn;
    }

    /** 当前列是否已对准机械手。 */
    public boolean isAlignedTo(Integer column) {
        return drum.isAlignedTo(column);
    }

    /** 转筒归位到默认列（维护/复位）。 */
    public void homeDrum(TaskId taskId) {
        if (!drum.isAlignedTo(1)) {
            rotateDrum(taskId, 1);
        }
    }

    // ── 机械手行为（子实体 → 聚合根发布事件） ──────────────────

    /** 校验机械手当前是否允许抓盘。 */
    public void validatePickDisc() {
        robot.validatePickDisc();
    }

    /**
     * 机械手从盘匣槽位抓取光盘。
     *
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceLocation 源槽位坐标
     */
    public void pickDisc(TaskId taskId, DiscId discId, DiscPosition sourceLocation) {
        addAll(robot.pickDisc(deviceId, taskId, discId, sourceLocation));
    }

    /**
     * 机械手携带光盘移动到目标位置。
     *
     * @param taskId 任务ID
     * @param discId 光盘ID
     * @param target 目标位置
     */
    public void carryMove(TaskId taskId, DiscId discId, CarryTarget target) {
        addAll(robot.carryMove(deviceId, taskId, discId, target));
    }

    /**
     * 机械手将携带的光盘放置到目标位置。
     *
     * @param taskId     任务ID
     * @param discId     光盘ID
     * @param targetType 目标类型（盘匣槽位/光驱）
     * @param targetRef  目标引用（槽位索引或光驱ID）
     */
    public void placeDisc(TaskId taskId, DiscId discId, LocationType targetType, Long targetRef) {
        addAll(robot.placeDisc(deviceId, taskId, discId, targetType, targetRef));
    }

    /**
     * 记录机械手掉盘/卡盘异常，机械手进入故障状态。
     *
     * @param taskId           任务ID
     * @param discId           光盘ID
     * @param abnormalPosition 异常位置
     * @param errorCode        错误码
     */
    public void robotDropAbnormal(TaskId taskId, DiscId discId, String abnormalPosition, String errorCode) {
        addAll(robot.dropAbnormal(deviceId, taskId, discId, abnormalPosition, errorCode));
    }

    /**
     * 校验机械手目标盘匣并解析为搬运目标。
     * <p>只做领域规则校验，不执行硬件移动、不改变机械手状态；真正的硬件移动
     * 由应用层调用 {@code DeviceExecution.carryMove(...)} 完成，成功后调用
     * {@link #robotArmMovedTo(CarryTarget)} 更新位置并发布事件。</p>
     *
     * @param layer        层号（1 基）
     * @param magazineSlot 层内盘匣位（1 基）
     * @return 解析后的搬运目标，供硬件执行使用
     */
    public CarryTarget resolveRobotArmTarget(Integer layer, Integer magazineSlot) {
        return CarryTarget.toMagazine(drum.resolveCurrentMagazinePosition(layer, magazineSlot));
    }

    /**
     * 记录机械手已移动到目标位置（硬件执行成功后调用）。
     *
     * @param target 已到达的目标位置
     */
    public void robotArmMovedTo(CarryTarget target) {
        addAll(robot.moveTo(deviceId, target));
    }

    /**
     * 标记机械手故障，机械手进入故障状态。
     *
     * @param reason 故障原因
     */
    public void markRobotFault(String reason) {
        addAll(robot.markFault(deviceId, reason));
    }

    /** 校验机械手当前是否允许归位。 */
    public void validateHomeRobotArm() {
        robot.validateHome();
    }

    /** 机械手归位到安全原点；携带光盘时拒绝归位。 */
    public void homeRobotArm() {
        addAll(robot.home(deviceId));
    }

    /** 清除机械手故障，使其恢复空闲状态；非故障状态时无操作。 */
    public void clearRobotFault() {
        addAll(robot.clearFault(deviceId));
    }

    /**
     * 光盘归还开始。
     *
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceDriveId  源光驱ID
     * @param homeLocation   光盘原位坐标
     */
    public void startReturn(TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addAll(robot.startReturn(deviceId, taskId, discId, sourceDriveId, homeLocation));
    }

    /**
     * 光盘归还完成。
     *
     * @param taskId         任务ID
     * @param discId         光盘ID
     * @param sourceDriveId  源光驱ID
     * @param homeLocation   光盘原位坐标
     */
    public void finishReturn(TaskId taskId, DiscId discId, DriveId sourceDriveId, DiscPosition homeLocation) {
        addAll(robot.finishReturn(deviceId, taskId, discId, sourceDriveId, homeLocation));
    }

    /**
     * 光盘归还失败。
     *
     * @param taskId    任务ID
     * @param discId    光盘ID
     * @param errorCode 错误码
     * @param reason    失败原因
     */
    public void failReturn(TaskId taskId, DiscId discId, String errorCode, String reason) {
        addAll(robot.failReturn(deviceId, taskId, discId, errorCode, reason));
    }

    /**
     * 将子实体返回的领域事件批量加入当前聚合事件列表。
     *
     * @param events 子实体返回的领域事件
     */
    private void addAll(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            addEvent(event);
        }
    }
}
