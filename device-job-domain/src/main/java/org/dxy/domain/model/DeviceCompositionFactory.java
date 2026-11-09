package org.dxy.domain.model;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscAvailability;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.domain.model.vo.DiscStatus;
import org.dxy.domain.model.vo.MagazineOpenState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 领域工厂：根据设备型号决定 Device/Drive/Magazine/Disc 的结构、ID 与槽位关系。
 * <p>只创建领域对象，不访问 Repository/Mapper/DAO。</p>
 */
@Component
@RequiredArgsConstructor
public class DeviceCompositionFactory {

    private final IdGenerator idGenerator;

    public DeviceComposition create(DeviceId deviceId, String ip, Integer port, DeviceModel model) {
        if (model == null) {
            throw new IllegalArgumentException("设备型号不能为空");
        }
        DeviceId id = deviceId;
        Device device = Device.create(id, ip, port, model);


        Drum drum = model.drum();
        List<Drive> drives = new ArrayList<>();
        for (int i = 0; i < model.getDrives(); i++) {
            drives.add(Drive.create(
                    DriveId.builder().value(idGenerator.generateId()).build(), deviceId));
        }

        List<Magazine> magazines = new ArrayList<>();
        List<Disc> discs = new ArrayList<>();
        for (int c = 1; c <= drum.getColumns(); c++) {
            for (int l = 1; l <= drum.getLayers(); l++) {
                for (int m = 1; m <= drum.getMagazinesPerLayer(); m++) {
                    MagazineId magazineId = MagazineId.builder()
                            .value(idGenerator.generateId()).build();
                    for (int d = 1; d <= drum.getSlotsPerMagazine(); d++) {
                        DiscId discId = DiscId.builder()
                                .value(idGenerator.generateId()).build();
                        DiscLocation home = new DiscLocation.InMagazineSlot(magazineId, d);
                        discs.add(Disc.load(discId, "DISC-" + discId.value(),
                                null, null, 0L, DiscAvailability.PENDING,
                                home, DiscStatus.IN_LIBRARY, home, deviceId));
                    }
                    magazines.add(Magazine.load(id, magazineId, c, l, m,
                            MagazineOpenState.CLOSED));
                }
            }
        }
        return new DeviceComposition(device, drives, magazines, discs);
    }



}
