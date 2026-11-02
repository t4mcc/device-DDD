package org.dxy.cases.policy;

import com.google.common.eventbus.EventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.event.DomainEvent;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.model.vo.DiscStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 跨聚合状态同步桥梁：按事实的来源/目标分流，
 * 保证 Disc / Magazine / Drive 三处台账写侧一致（读模型投影不能替代聚合状态更新）。
 */
@Slf4j
@Component
@Transactional
@RequiredArgsConstructor
public class StateSyncPolicy {

    private final EventBus eventBus;
    private final DiscRepository discRepository;
    private final DriveRepository driveRepository;

    /** 抓自槽位：释放槽位 + 光盘→机械手携带 */
    public void onDiscPicked(TaskId taskId, DiscId discId, Magazine magazine, Integer slotIndex) {
        Disc disc = discRepository.getById(discId);
        if (disc != null) {
            disc.updateLocation(taskId, DiscStatus.CARRIED, new DiscLocation.Carried());
            discRepository.save(disc);
            flush(disc);
        }
    }

    /** 抓自光驱抽片：释放光驱 + 光盘→机械手携带 */
    public void onDiscPickedFromDrive(TaskId taskId, DiscId discId, DriveId driveId) {
        Drive drive = driveRepository.getById(driveId);
        if (drive != null) {
            drive.release(taskId);
            driveRepository.save(drive);
            flush(drive);
        }
        Disc disc = discRepository.getById(discId);
        if (disc != null) {
            disc.updateLocation(taskId, DiscStatus.CARRIED, new DiscLocation.Carried());
            discRepository.save(disc);
            flush(disc);
        }
    }

    /** 放入光驱抽片：光驱装载登记 + 光盘→在光驱 */
    public void onDiscPlacedToDrive(TaskId taskId, DiscId discId, DriveId driveId) {
        Drive drive = driveRepository.getById(driveId);
        if (drive != null) {
            drive.loadDisc(taskId, discId);
            driveRepository.save(drive);
            flush(drive);
        }
        Disc disc = discRepository.getById(discId);
        if (disc != null) {
            disc.updateLocation(taskId, DiscStatus.IN_DRIVE, new DiscLocation.InDrive(driveId));
            discRepository.save(disc);
            flush(disc);
        }
    }

    /** 放入槽位：槽位占用登记 + 光盘→在库 */
    public void onDiscPlacedToSlot(TaskId taskId, DiscId discId, Magazine magazine, DiscPosition slot) {
        Disc disc = discRepository.getById(discId);
        if (disc != null) {
            disc.updateLocation(taskId, DiscStatus.IN_LIBRARY,
                    new DiscLocation.InMagazineSlot(magazine.getMagazineId(), slot.discSlot()));
            discRepository.save(disc);
            flush(disc);
        }
    }

    /** 归还原位：槽位占用 + 光盘→在库（原位） */
    public void onDiscReturned(TaskId taskId, DiscId discId, Magazine magazine, DiscPosition home) {
        onDiscPlacedToSlot(taskId, discId, magazine, home);
    }

    private void flush(org.dxy.domain.model.aggregate.Aggregate aggregate) {
        java.util.List<DomainEvent> events = aggregate.pullEvents();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    events.forEach(eventBus::post);
                }
            });
        } else {
            events.forEach(eventBus::post);
        }
    }
}
