package org.dxy.domain.port.repository;

import org.dxy.domain.model.vo.AcquiredResources;

import java.util.Optional;

/**
 * 烧录资源获取端口。
 *
 * <p>以单个原子操作同时获取「一个可用光盘 + 一个空闲光驱」，
 * 要么都成功，要么都失败（由调用方事务统一回滚）。</p>
 */
public interface BurnResourceRepository {

    Optional<AcquiredResources> acquireResources();
}
