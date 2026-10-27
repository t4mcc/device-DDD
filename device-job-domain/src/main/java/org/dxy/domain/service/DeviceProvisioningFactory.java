package org.dxy.domain.service;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.DeviceComposition;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.IdGenerator;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.MagazineOpenState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 领域工厂：根据设备型号决定 Device/Drive/Magazine/Disc 的结构、ID 与槽位关系。
 * <p>只创建领域对象，不访问 Repository/Mapper/DAO。</p>
 */
@Component
@RequiredArgsConstructor
public class DeviceProvisioningFactory {

    private final IdGenerator idGenerator;

    public DeviceComposition create(long deviceId, String deviceName,
                                    String ip, Integer port, DeviceModel model) {
        if (model == null) {
            throw new IllegalArgumentException("设备型号不能为空");
        }
        DeviceId id = DeviceId.builder().value(deviceId).build();
        Device device = Device.register(id, ip, port, model);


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
                    Map<Integer, DiscId> slots = new HashMap<>();
                    for (int d = 1; d <= drum.getSlotsPerMagazine(); d++) {
                        DiscId discId = DiscId.builder()
                                .value(idGenerator.generateId()).build();
                        DiscLocation home = new DiscLocation.InMagazineSlot(magazineId, d);
                        discs.add(Disc.load(discId, "DISC-" + discId.value(),
                                home, DiscStatus.IN_LIBRARY, home, deviceId));
                        slots.put(d, discId);
                    }
                    magazines.add(Magazine.load(id, magazineId, c, l, m,
                            MagazineOpenState.CLOSED, slots));
                }
            }
        }
        return new DeviceComposition(device, drives, magazines, discs, deviceName);
    }



}
