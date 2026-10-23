package org.dxy.domain.service;

import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.type.constant.RobotStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * 领域服务：移盘规划。
 * <p>负责跨聚合的前置条件组合校验与动作序列规划；只读取领域对象，
 * 不调用 PLC、不访问仓储、不划事务。执行由应用层负责。</p>
 */
public class DiscMovePlanner {

    /** 槽位 → 光驱：装盘。 */
    public MovePlan planLoad(Disc disc, Magazine source, RobotArm robot, Drive target, Device device,
                             DiscPosition sourcePos) {
        validateCommon(disc, robot, device);
        require(source != null, "源盘匣不存在");
        require(target != null, "目标光驱不存在");
        require(sourcePos != null, "光盘不在盘匣槽位");
        require(disc.isInLibrary(), "光盘不在库: " + disc.getStatus());
        require(containsDisc(source, sourcePos, disc.getDiscId()), "源槽位没有该光盘");
        require(target.getCurrentDiscId() == null, "光驱内已有光盘: " + target.getDriveId().value());

        List<MoveStep> steps = new ArrayList<>();
        addRotateIfNeeded(steps, device, sourcePos.column(), MoveStep.ROTATE_TO_SOURCE);
        steps.add(MoveStep.OPEN_SOURCE);
        steps.add(MoveStep.PICK_DISC);
        steps.add(MoveStep.CLOSE_SOURCE);
        steps.add(MoveStep.CARRY_TO_TARGET);
        steps.add(MoveStep.EJECT_TRAY);
        steps.add(MoveStep.PLACE_DISC);
        steps.add(MoveStep.RETRACT_TRAY);
        return MovePlan.of(MovePlan.Kind.LOAD, sourcePos, null, target.getDriveId(), steps);
    }

    /** 槽位 → 槽位：库内移库。 */
    public MovePlan planMove(Disc disc, Magazine source, RobotArm robot,
                             Magazine target, Device device, DiscPosition sourcePos, DiscPosition targetPos) {
        validateCommon(disc, robot, device);
        require(source != null, "源盘匣不存在");
        require(target != null, "目标盘匣不存在");
        require(sourcePos != null, "光盘不在盘匣槽位");
        require(targetPos != null, "目标槽位缺失");
        require(disc.isInLibrary(), "光盘不在库: " + disc.getStatus());
        require(containsDisc(source, sourcePos, disc.getDiscId()), "源槽位没有该光盘");
        require(targetSlotFree(target, targetPos, disc.getDiscId()), "目标槽位已被占用");

        List<MoveStep> steps = new ArrayList<>();
        addRotateIfNeeded(steps, device, sourcePos.column(), MoveStep.ROTATE_TO_SOURCE);
        steps.add(MoveStep.OPEN_SOURCE);
        steps.add(MoveStep.PICK_DISC);
        steps.add(MoveStep.CLOSE_SOURCE);
        steps.add(MoveStep.CARRY_TO_TARGET);
        addRotateIfNeeded(steps, device, targetPos.column(), MoveStep.ROTATE_TO_TARGET);
        steps.add(MoveStep.OPEN_TARGET);
        steps.add(MoveStep.PLACE_DISC);
        steps.add(MoveStep.CLOSE_TARGET);
        return MovePlan.of(MovePlan.Kind.MOVE, sourcePos, targetPos, null, steps);
    }

    // ── 跨聚合前置条件 ──────────────────────────────────────────

    /** 光驱 → 槽位：还盘。 */
    public MovePlan planReturn(Disc disc, Drive source, Magazine target, Device device,
                               DiscPosition targetPos) {
        validateCommon(disc, device.getRobot(), device);
        require(source != null, "源光驱不存在");
        require(target != null, "目标盘匣不存在");
        require(targetPos != null, "目标槽位缺失");
        require(disc.getCurrentLocation() instanceof DiscLocation.InDrive, "光盘不在光驱内");
        require(targetSlotFree(target, targetPos, disc.getDiscId()), "目标槽位已被占用");

        List<MoveStep> steps = new ArrayList<>();
        steps.add(MoveStep.EJECT_TRAY);
        steps.add(MoveStep.PICK_FROM_DRIVE);
        steps.add(MoveStep.RETRACT_TRAY);
        steps.add(MoveStep.CARRY_TO_TARGET);
        addRotateIfNeeded(steps, device, targetPos.column(), MoveStep.ROTATE_TO_TARGET);
        steps.add(MoveStep.OPEN_TARGET);
        steps.add(MoveStep.PLACE_DISC);
        steps.add(MoveStep.CLOSE_TARGET);
        return MovePlan.of(MovePlan.Kind.RETURN, null, targetPos, null, steps);
    }

    private void validateCommon(Disc disc, RobotArm robot, Device device) {
        require(disc != null, "光盘不存在");
        require(robot != null, "机械手不存在");
        require(device != null, "设备不存在");
        require(robot.getCarryingDiscId() == null, "机械手已携带光盘");
        require(robot.getStatus() == RobotStatus.IDLE, "机械手不在空闲状态: " + robot.getStatus());
    }

    private boolean containsDisc(Magazine source, DiscPosition pos, DiscId discId) {
        return discId != null && discId.equals(source.getSlots().get(pos.discIndex()));
    }

    private boolean targetSlotFree(Magazine target, DiscPosition pos, DiscId discId) {
        DiscId occupant = target.getSlots().get(pos.discIndex());
        return occupant == null || occupant.equals(discId);
    }

    private void addRotateIfNeeded(List<MoveStep> steps, Device device, int column, MoveStep step) {
        if (!device.isAlignedTo(column)) {
            steps.add(step);
        }
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
