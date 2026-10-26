package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.TaskType;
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
            case PICK_DISC -> {
                requireDisc(command.discId());
                yield command;
            }
            case MOVE, BURN, SCAN, MIGRATE -> {
                requireDrive(command.driveId());
                requireDisc(command.discId());
                yield command;
            }
            case PLACE_DISC -> resolvePlaceDisc(command, device);
            default -> command;
        };
    }

    private CreateTaskCommand resolvePlaceDisc(CreateTaskCommand command, Device device) {
        DiscId discId = command.discId();
        if (discId == null) {
            discId = device != null && device.getRobot() != null
                    ? device.getRobot().getCarryingDiscId() : null;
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

    private DiscPosition homePosition(Disc disc) {
        if (!(disc.getHomeLocation() instanceof DiscLocation.InMagazineSlot slot)) {
            throw new IllegalStateException("光盘没有盘匣原位，无法归还: " + disc.getDiscId().value());
        }
        Magazine magazine = magazineRepository.getById(slot.magazineId());
        if (magazine == null) {
            throw new IllegalStateException("光盘原位盘匣不存在: " + slot.magazineId().value());
        }
        return magazine.toPosition(slot.slotIndex());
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
                .targetSlot(command.targetSlot());
    }
}
