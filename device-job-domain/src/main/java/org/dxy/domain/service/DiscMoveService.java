package org.dxy.domain.service;

import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DiscId;

/**
 * 移盘领域服务：专门用于“移盘 / 还盘”这一组连续设备动作。
 *
 * <p>内部集成的原子能力顺序为：盘匣弹出 → 机械手取盘 → 盘匣关闭 →
 * 机械手移动 → 光驱弹出 → 机械手放盘 → 光驱关闭；还盘时从光驱取盘并回到目标槽位。</p>
 *
 * <p>如果只需要单独控制盘匣弹出、机械手取盘、光驱弹出等原子能力，
 * 应直接调用对应聚合（如 {@code Magazine#open}、{@code Device#pickDisc}、
 * {@code Drive#ejectTray}），不要经过本领域服务。</p>
 */
public interface DiscMoveService {

    /**
     * 执行一次移盘或还盘，方向由 {@code from} / {@code to} 决定：
     * 槽位 → 光驱、槽位 → 槽位、光驱 → 槽位。
     */
    DiscMoveResult move(DiscId discId, DiscLocation from, DiscLocation to);
}
