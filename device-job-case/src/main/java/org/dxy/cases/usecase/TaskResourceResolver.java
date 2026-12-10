package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.DiscSide;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DiscSideRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.model.vo.TaskType;
import org.springframework.stereotype.Component;

/**
 * 任务资源校验：命令只携带资源 ID，这里校验 ID 是否存在；
 * 放盘缺少 discId 时允许从机械手当前携带状态补全。
 */
@Component
@RequiredArgsConstructor
public class TaskResourceResolver {

    private final MagazineRepository magazineRepository;
    private final DiscRepository discRepository;
    private final DiscSideRepository discSideRepository;
    private final DriveRepository driveRepository;

    public CreateTaskCommand resolve(CreateTaskCommand command, Device device) {
        if (command == null || command.taskType() == null) {
            return command;
        }
        return switch (command.taskType()) {
            case OPEN_MAGAZINE, CLOSE_MAGAZINE -> {
                requireMagazine(command.magazineId());
                yield command;
            }
            case INITIALIZE_SLOT -> {
                requireMagazine(command.magazineId());
                if (command.targetSlot() == null) {
                    throw new IllegalArgumentException("缺少初始化槽位");
                }
                if (device != null && device.getDrum() != null
                        && (command.targetSlot() < 1
                        || command.targetSlot() > device.getDrum().getSlotsPerMagazine())) {
                    throw new IllegalArgumentException("初始化槽位超出盘匣范围: " + command.targetSlot());
                }
                yield command;
            }
            case PICK_DISC -> {
                requireDisc(command.discId());
                yield command;
            }
            case MOVE -> resolveMove(command, device);
            case BURN -> {
                requireDrive(command.driveId());
                requireBurnableDisc(command.discId());
                yield command;
            }
            case SCAN -> {
                requireDrive(command.driveId());
                requireDisc(command.discId());
                yield command;
            }
            case MIGRATE -> resolveMigrate(command);
            case PLACE_DISC -> resolvePlaceDisc(command, device);
            default -> command;
        };
    }

    private CreateTaskCommand resolveMigrate(CreateTaskCommand command) {
        requireDrive(command.driveId());
        requireDisc(command.discId());
        return command;
    }

    private CreateTaskCommand resolvePlaceDisc(CreateTaskCommand command, Device device) {
        DiscId discId = command.discId();
        if (discId == null && device != null) {
            Disc carried = discRepository.findCarried(device.getDeviceId());
            discId = carried != null ? carried.getDiscId() : null;
        }
        if (discId == null) {
            throw new IllegalStateException("机械手未携带光盘，无法放盘");
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null) {
            throw new IllegalArgumentException("光盘不存在: " + discId.value());
        }

        CreateTaskCommand.CreateTaskCommandBuilder builder = copy(command).discId(discId);
        if (command.driveId() != null) {
            requireDrive(command.driveId());
            return builder.targetLocation(null).build();
        }
        DiscPosition target = command.targetLocation() != null
                ? command.targetLocation() : homePosition(disc);
        return builder.targetLocation(target).build();
    }

    private CreateTaskCommand resolveMove(CreateTaskCommand command, Device device) {
        if (command.magazineId() != null) {
            return resolveMoveToSlot(command, device);
        }
        if (command.driveId() == null) {
            throw new IllegalArgumentException("移盘必须指定目标盘匣槽位或目标光驱");
        }
        return resolveMoveByDrive(command, device);
    }

    private CreateTaskCommand resolveMoveToSlot(CreateTaskCommand command, Device device) {
        if (command.discId() == null) {
            throw new IllegalArgumentException("移盘到槽位必须指定光盘ID");
        }
        if (command.targetSlot() == null) {
            throw new IllegalArgumentException("缺少目标槽位");
        }
        Magazine magazine = magazineRepository.getById(command.magazineId());
        if (magazine == null) {
            throw new IllegalArgumentException("盘匣不存在: " + command.magazineId().value());
        }
        Disc disc = discRepository.getById(command.discId());
        if (disc == null) {
            throw new IllegalArgumentException("光盘不存在: " + command.discId().value());
        }
        requireSameDevice(device, magazine, disc);
        if (device != null && device.getDrum() != null
                && (command.targetSlot() < 1 || command.targetSlot() > device.getDrum().getSlotsPerMagazine())) {
            throw new IllegalArgumentException("目标槽位超出盘匣范围: " + command.targetSlot());
        }
        Disc occupant = discRepository.findByCurrentSlot(command.magazineId(), command.targetSlot());
        if (occupant != null && !occupant.getDiscId().equals(disc.getDiscId())) {
            throw new DomainException("目标槽位已被占用: " + command.targetSlot());
        }
        return command;
    }

    /** 目标为光驱；未指定 discId 时保持旧“还盘”语义，目标改为原盘匣槽位。 */
    private CreateTaskCommand resolveMoveByDrive(CreateTaskCommand command, Device device) {
        requireDrive(command.driveId());
        Drive drive = driveRepository.getById(command.driveId());
        if (drive == null) {
            throw new IllegalArgumentException("光驱不存在: " + command.driveId().value());
        }
        if (command.discId() != null) {
            requireDisc(command.discId());
            Disc disc = discRepository.getById(command.discId());
            requireSameDevice(device, drive, disc);
            return command;
        }
        Disc disc = discRepository.findByCurrentDrive(command.driveId());
        if (disc == null) {
            throw new IllegalStateException("光驱内没有光盘: " + command.driveId().value());
        }
        if (!(disc.getCurrentLocation() instanceof DiscLocation.InDrive from)
                || !from.driveId().equals(drive.getDriveId())) {
            throw new IllegalStateException("光盘不在该光驱内: " + disc.getDiscId().value());
        }
        if (!(disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot home)) {
            throw new IllegalStateException("光盘没有原盘匣位置: " + disc.getDiscId().value());
        }
        Magazine magazine = magazineRepository.getById(home.magazineId());
        if (magazine == null) {
            throw new IllegalStateException("光盘原盘匣不存在: " + home.magazineId().value());
        }
        requireSameDevice(device, drive, disc, magazine);
        return copy(command).discId(disc.getDiscId())
                .magazineId(home.magazineId()).targetSlot(home.discSlot()).build();
    }

    private void requireSameDevice(Device device, Drive drive, Disc disc) {
        DeviceId deviceId = device != null ? device.getDeviceId() : null;
        if (deviceId == null
                || !deviceId.equals(drive.getDeviceId())
                || !deviceId.equals(disc.getDeviceId())) {
            throw new IllegalStateException("不允许跨设备移盘: " + (deviceId != null ? deviceId.value() : null));
        }
    }

    private void requireSameDevice(Device device, Magazine magazine, Disc disc) {
        DeviceId deviceId = device != null ? device.getDeviceId() : null;
        if (deviceId == null
                || !deviceId.equals(magazine.getDeviceId())
                || !deviceId.equals(disc.getDeviceId())) {
            throw new IllegalStateException("不允许跨设备移盘: " + (deviceId != null ? deviceId.value() : null));
        }
    }

    private void requireSameDevice(Device device, Drive drive, Disc disc, Magazine magazine) {
        DeviceId deviceId = device != null ? device.getDeviceId() : null;
        if (deviceId == null
                || !deviceId.equals(drive.getDeviceId())
                || !deviceId.equals(disc.getDeviceId())
                || !deviceId.equals(magazine.getDeviceId())) {
            throw new IllegalStateException("不允许跨设备还盘: " + (deviceId != null ? deviceId.value() : null));
        }
    }
    private DiscPosition homePosition(Disc disc) {
        DiscLocation.InMagazineSlot slot = disc.requireHomeMagazineLocation();
        Magazine magazine = magazineRepository.getById(slot.magazineId());
        if (magazine == null) {
            throw new IllegalStateException("光盘原位盘匣不存在: " + slot.magazineId().value());
        }
        return magazine.toPosition(slot.discSlot());
    }
    private void requireMagazine(MagazineId magazineId) {
        if (magazineId == null) {
            throw new IllegalArgumentException("缺少盘匣 ID");
        }
        if (magazineRepository.getById(magazineId) == null) {
            throw new IllegalArgumentException("盘匣不存在: " + magazineId.value());
        }
    }

    private void requireDisc(DiscId discId) {
        if (discId == null) {
            throw new IllegalArgumentException("缺少光盘 ID");
        }
        if (discRepository.getById(discId) == null) {
            throw new IllegalArgumentException("光盘不存在: " + discId.value());
        }
    }

    private void requireBurnableDisc(DiscId discId) {
        if (discId == null) {
            throw new IllegalArgumentException("缺少光盘 ID");
        }
        Disc disc = discRepository.getById(discId);
        if (disc == null) {
            throw new IllegalArgumentException("光盘不存在: " + discId.value());
        }
        if (!disc.hasRegisteredSpec()) {
            throw new DomainException("光盘未登记型号: " + discId.value());
        }
        if (!disc.isInLibrary()) {
            throw new DomainException("光盘不在盘匣槽位: " + discId.value());
        }
        DiscSide side = discSideRepository.findByDiscIdAndSide(disc.getDiscId(), disc.getFaceUpSide());
        if (side == null || !side.isWritable()) {
            throw new DomainException("光盘当前盘面不可写: " + discId.value() + " / " + disc.getFaceUpSide());
        }
    }

    private void requireDrive(DriveId driveId) {
        if (driveId == null) {
            throw new IllegalArgumentException("缺少目标光驱 ID");
        }
        if (driveRepository.getById(driveId) == null) {
            throw new IllegalArgumentException("光驱不存在: " + driveId.value());
        }
    }

    private CreateTaskCommand.CreateTaskCommandBuilder copy(CreateTaskCommand command) {
        return CreateTaskCommand.builder()
                .taskType(command.taskType())
                .deviceId(command.deviceId())
                .discId(command.discId())
                .driveId(command.driveId())
                .magazineId(command.magazineId())
                .targetLocation(command.targetLocation())
                .targetColumn(command.targetColumn())
                .targetLayer(command.targetLayer())
                .targetSlot(command.targetSlot())
                .logicalDiscId(command.logicalDiscId())
                .fileIds(command.fileIds())
                .migrateReturnMode(command.migrateReturnMode());
    }
}
