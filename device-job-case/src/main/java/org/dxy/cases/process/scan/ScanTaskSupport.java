package org.dxy.cases.process.scan;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.springframework.stereotype.Component;

/**
 * 扫描阶段资源解析：从 Task/Spec/Disc 读取阶段所需 ID 与位置。
 */
@Component
@RequiredArgsConstructor
public class ScanTaskSupport {

    private final DiscRepository discRepository;
    private final MagazineRepository magazineRepository;

    public ScanSpec spec(Task task) {
        if (!(task.getSpec() instanceof ScanSpec spec)) {
            throw new IllegalStateException("扫描任务规格缺失: " + task.getTaskId().value());
        }
        return spec;
    }

    public DiscId discId(Task task) {
        return spec(task).discId();
    }

    public DriveId driveId(Task task) {
        return spec(task).driveId();
    }

    public Disc disc(Task task) {
        Disc disc = discRepository.getById(discId(task));
        if (disc == null) {
            throw new IllegalStateException("光盘不存在: " + discId(task).value());
        }
        return disc;
    }

    public DiscPosition sourceLocation(Task task) {
        return positionOf(disc(task).getCurrentLocation());
    }

    public DiscPosition homeLocation(Task task) {
        return positionOf(disc(task).getHomeLocation());
    }

    private DiscPosition positionOf(DiscLocation location) {
        if (location instanceof DiscLocation.InMagazineSlot slot) {
            var magazine = magazineRepository.getById(slot.magazineId());
            return magazine != null ? magazine.toPosition(slot.discSlot()) : null;
        }
        return null;
    }
}
