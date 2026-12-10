package org.dxy.cases.support;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.DiscDriveSpec;
import org.dxy.domain.model.aggregate.spec.InitializeSlotSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.springframework.stereotype.Component;

/**
 * 任务设备解析：Task 不保存设备，执行时从任务资源反推所属设备。
 */
@Component
@RequiredArgsConstructor
public class TaskDeviceResolver {

    private final DeviceRepository deviceRepository;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;
    private final MagazineRepository magazineRepository;

    public DeviceId resolve(Task task) {
        if (task == null || task.getSpec() == null) {
            return null;
        }
        if (task.getSpec() instanceof DiscDriveSpec spec) {
            return resolve(spec.driveId(), spec.discId());
        }
        if (task.getSpec() instanceof MoveSpec spec) {
            return resolveMove(spec);
        }
        if (task.getSpec() instanceof OpenMagazineSpec spec) {
            return magazineDevice(spec.magazineId());
        }
        if (task.getSpec() instanceof CloseMagazineSpec spec) {
            return magazineDevice(spec.magazineId());
        }
        if (task.getSpec() instanceof InitializeSlotSpec spec) {
            return magazineDevice(spec.magazineId());
        }
        if (task.getSpec() instanceof PickDiscSpec spec) {
            return discDevice(spec.discId());
        }
        if (task.getSpec() instanceof PlaceDiscSpec spec) {
            return resolve(spec.driveId(), spec.discId());
        }
        if (task.getSpec() instanceof ClearDriveFaultSpec spec) {
            Drive drive = driveRepository.getById(spec.driveId());
            return drive != null ? drive.getDeviceId() : null;
        }
        // 转筒、机械手、清障等无资源任务：当前仅支持单设备场景
        var devices = deviceRepository.list();
        return devices.size() == 1 ? devices.get(0).getDeviceId() : null;
    }

    private DeviceId resolve(org.dxy.domain.model.vo.id.DriveId driveId,
                             org.dxy.domain.model.vo.id.DiscId discId) {
        if (driveId != null) {
            Drive drive = driveRepository.getById(driveId);
            if (drive != null && drive.getDeviceId() != null) {
                return drive.getDeviceId();
            }
        }
        return discDevice(discId);
    }

    private DeviceId discDevice(org.dxy.domain.model.vo.id.DiscId discId) {
        if (discId == null) {
            return null;
        }
        Disc disc = discRepository.getById(discId);
        return disc != null ? disc.getDeviceId() : null;
    }

    private DeviceId magazineDevice(org.dxy.domain.model.vo.id.MagazineId magazineId) {
        if (magazineId == null) {
            return null;
        }
        Magazine magazine = magazineRepository.getById(magazineId);
        return magazine != null ? magazine.getDeviceId() : null;
    }

    /** 移盘设备：优先目标槽位/光驱所属设备，回退光盘所属设备。 */
    private DeviceId resolveMove(MoveSpec spec) {
        if (spec.target() instanceof MoveTarget.ToSlot toSlot) {
            DeviceId deviceId = magazineDevice(toSlot.magazineId());
            if (deviceId != null) {
                return deviceId;
            }
        }
        if (spec.target() instanceof MoveTarget.ToDrive toDrive) {
            DeviceId deviceId = resolve(toDrive.driveId(), null);
            if (deviceId != null) {
                return deviceId;
            }
        }
        return discDevice(spec.discId());
    }
}
