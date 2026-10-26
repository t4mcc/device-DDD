package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.TaskType;
import org.springframework.stereotype.Component;

/**
 * 任务资源解析：UI 只提交物理位置，由后端解析成盘匣/光盘 ID 并校验资源存在。
 * <p>显式 ID 优先，位置字段作为兜底，因此旧调用方无需改动。</p>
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
            case OPEN_MAGAZINE, CLOSE_MAGAZINE -> resolveMagazine(command);
            case PICK_DISC -> resolveDisc(command);
            case MOVE, BURN, SCAN, MIGRATE -> resolveDiscWithDrive(command);
            case PLACE_DISC -> resolvePlaceDisc(command, device);
            default -> command;
        };
    }

    private CreateTaskCommand resolveMagazine(CreateTaskCommand command) {
        if (command.magazineId() != null) {
            requireMagazine(command.magazineId());
            return command;
        }
        Magazine magazine = magazineRepository.findByCoordinate(
                required(command.targetColumn(), "column"),
                required(command.targetLayer(), "layer"),
                required(command.targetSlot(), "slot"));
        if (magazine == null) {
            throw new IllegalArgumentException("盘匣不存在: "
                    + command.targetColumn() + "-" + command.targetLayer() + "-" + command.targetSlot());
        }
        return copy(command).magazineId(magazine.getMagazineId()).build();
    }

    private CreateTaskCommand resolveDisc(CreateTaskCommand command) {
        if (command.discId() != null) {
            requireDisc(command.discId());
            return command;
        }
        DiscPosition position = source(command);
        Disc disc = discRepository.findByPosition(
                position.column(), position.layer(), position.slot(), position.discIndex());
        if (disc == null) {
            throw new IllegalArgumentException("光盘不存在于指定位置: " + position.positionKey());
        }
        return copy(command).discId(disc.getDiscId()).build();
    }

    private CreateTaskCommand resolveDiscWithDrive(CreateTaskCommand command) {
        if (command.driveId() == null) {
            throw new IllegalArgumentException("缺少目标光驱 ID");
        }
        if (driveRepository.getById(command.driveId()) == null) {
            throw new IllegalArgumentException("光驱不存在: " + command.driveId().value());
        }
        return resolveDisc(command);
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
            if (driveRepository.getById(command.driveId()) == null) {
                throw new IllegalArgumentException("光驱不存在: " + command.driveId().value());
            }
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

    private DiscPosition source(CreateTaskCommand command) {
        DiscPosition position = command.sourceLocation();
        if (position == null) {
            throw new IllegalArgumentException("缺少源位置（column/layer/slot/discIndex）或 discId");
        }
        return position;
    }

    private void requireMagazine(org.dxy.domain.model.vo.id.MagazineId magazineId) {
        if (magazineRepository.getById(magazineId) == null) {
            throw new IllegalArgumentException("盘匣不存在: " + magazineId.value());
        }
    }

    private void requireDisc(DiscId discId) {
        if (discRepository.getById(discId) == null) {
            throw new IllegalArgumentException("光盘不存在: " + discId.value());
        }
    }

    private CreateTaskCommand.CreateTaskCommandBuilder copy(CreateTaskCommand command) {
        return CreateTaskCommand.builder()
                .taskType(command.taskType())
                .deviceId(command.deviceId())
                .discId(command.discId())
                .driveId(command.driveId())
                .magazineId(command.magazineId())
                .sourceLocation(command.sourceLocation())
                .targetLocation(command.targetLocation())
                .targetColumn(command.targetColumn())
                .targetLayer(command.targetLayer())
                .targetSlot(command.targetSlot());
    }

    private int required(Integer value, String name) {
        if (value == null) {
            throw new IllegalArgumentException("缺少位置参数: " + name);
        }
        return value;
    }
}
