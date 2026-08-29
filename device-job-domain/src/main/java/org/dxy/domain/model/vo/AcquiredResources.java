package org.dxy.domain.model.vo;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;

/**
 * 原子获取的资源对：一个可用光盘 + 一个空闲光驱。
 */
public record AcquiredResources(Disc disc, Drive drive) {
}
