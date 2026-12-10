package org.dxy.domain.port.repository;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.DiscModel;
import org.dxy.domain.model.vo.DiscSerialNumber;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.MagazineId;

import java.util.List;

public interface DiscRepository extends BaseRepository<Disc, DiscId> {

    /** 序列号是否已被某张光盘绑定。 */
    boolean existsBySerialNumber(DiscSerialNumber serialNumber);

    List<Disc> listAvailable();

    /** 按策略范围查找可用光盘：设备 + 多个绑定盘匣 + 固定型号。 */
    List<Disc> listAvailableForStrategy(DeviceId deviceId, List<MagazineId> magazineIds, DiscModel model);

    /**
     * 按 列/层/盘匣/盘位 取光盘（不限定状态，由调用方判断是否在库）。
     * <p>用于人工手动抓盘：UI 指定到具体哪一张盘。</p>
     *
     * @return 不存在时返回 null
     */
    Disc getOneByPosition(DeviceId deviceId, int column, int layer, int magazineSlot, int discSlot);

    /** 按当前位置查询光驱内的光盘 */
    Disc findByCurrentDrive(org.dxy.domain.model.vo.id.DriveId driveId);

    /** 按盘匣槽位查询当前位置上的光盘 */
    Disc findByCurrentSlot(MagazineId magazineId, int slotIndex);

    /** 查询某设备机械手当前携带的光盘（位置由 Disc 权威维护） */
    Disc findCarried(DeviceId deviceId);
}
