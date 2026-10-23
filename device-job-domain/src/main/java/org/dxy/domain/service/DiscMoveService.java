package org.dxy.domain.service;

/**
 * 移盘领域服务：只接收应用层已加载好的聚合上下文，不接收 ID、不访问 Repository。
 * <p>移盘/还盘由 {@link DiscMoveContext} 中的聚合与位置表达。</p>
 */
public interface DiscMoveService {

    /** 执行一次移盘或还盘；方向由上下文中的聚合/位置决定。 */
    DiscMoveResult move(DiscMoveContext context);
}
