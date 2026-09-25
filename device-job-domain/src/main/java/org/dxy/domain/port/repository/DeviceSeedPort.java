package org.dxy.domain.port.repository;

/**
 * 设备资源播种端口：按设备布局生成盘匣与光盘初始台账。
 * <p>用于注册设备时初始化默认配置（6 列 × 15 层 × 5 盘匣 × 12 盘、4 光驱、1 机械手）。</p>
 */
public interface DeviceSeedPort {

    void seedMagazinesAndDiscs(long deviceId,
                               int columns,
                               int layers,
                               int magazinesPerLayer,
                               int slotsPerMagazine);
}
