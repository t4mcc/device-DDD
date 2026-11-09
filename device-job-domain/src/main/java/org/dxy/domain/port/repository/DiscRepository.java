package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.List;

public interface DiscRepository {

    Disc getById(DiscId discId);

    void save(Disc disc);

    /** 序列号是否已被某张光盘绑定。 */
    boolean existsBySerialNumber(DiscSerialNumber serialNumber);

    List<Disc> findAvailable();

    /** 按策略范围查找可用光盘：设备 + 多个绑定盘匣 + 固定型号。 */
    List<Disc> findAvailableForStrategy(DeviceId deviceId, List<MagazineId> magazineIds, DiscModel model);

    /**
     * 按 列/层/盘匣/盘位 取光盘（不限定状态，由调用方判断是否在库）。
     * <p>用于人工手动抓盘：UI 指定到具体哪一张盘。</p>
     *
     * @param discIndex 盘位（1 基，匣内自上而下）
     * @return 不存在时返回 null
     */
    Disc findByPosition(DeviceId deviceId, int column, int layer, int magazineSlot, int discSlot);
}
