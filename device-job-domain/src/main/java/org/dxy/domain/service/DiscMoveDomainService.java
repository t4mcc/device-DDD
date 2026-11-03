package org.dxy.domain.service;

/**
 * 移盘领域服务：只接收应用层已加载好的聚合上下文，不接收 ID、不访问 Repository。
 * <p>移盘/还盘由 {@link DiscMoveContext} 中具体的密封子类型表达，
 * 每个方法只接受对应业务动作的上下文，避免运行期方向判断。</p>
 */
public interface DiscMoveDomainService {

    /** 槽位 → 光驱：从盘匣槽位移动到光驱。 */
    DiscMoveResult moveDiscFromSlotToDrive(DiscMoveContext.SlotToDrive context);

    /** 光驱 → 槽位：从光驱移动到盘匣槽位。 */
    DiscMoveResult moveDiscFromDriveToSlot(DiscMoveContext.DriveToSlot context);

    /** 槽位 → 槽位：从盘匣槽位移动到另一个盘匣槽位。 */
    DiscMoveResult moveDiscFromSlotToSlot(DiscMoveContext.SlotToSlot context);
}
