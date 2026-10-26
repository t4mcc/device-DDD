package org.dxy.cases.usecase;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.entity.RobotArm;
import org.dxy.domain.model.vo.DiscLocation;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskResourceResolverTest {

    private static final DeviceId DEVICE = DeviceId.builder().value(1L).build();

    private MagazineRepository magazineRepository;
    private DiscRepository discRepository;
    private DriveRepository driveRepository;
    private TaskResourceResolver resolver;

    @BeforeEach
    void setUp() {
        magazineRepository = mock(MagazineRepository.class);
        discRepository = mock(DiscRepository.class);
        driveRepository = mock(DriveRepository.class);
        resolver = new TaskResourceResolver(magazineRepository, discRepository, driveRepository);
    }

    @Test
    void 按位置解析盘匣ID() {
        Magazine magazine = mock(Magazine.class);
        MagazineId magazineId = MagazineId.builder().value(9L).build();
        when(magazine.getMagazineId()).thenReturn(magazineId);
        when(magazineRepository.findByCoordinate(1, 2, 3)).thenReturn(magazine);

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.OPEN_MAGAZINE)
                .deviceId(DEVICE)
                .targetColumn(1).targetLayer(2).targetSlot(3)
                .build(), null);

        assertEquals(magazineId, resolved.magazineId());
    }

    @Test
    void 显式盘匣ID优先于位置() {
        MagazineId magazineId = MagazineId.builder().value(9L).build();
        when(magazineRepository.getById(magazineId)).thenReturn(mock(Magazine.class));
        CreateTaskCommand command = CreateTaskCommand.builder()
                .taskType(TaskType.OPEN_MAGAZINE)
                .deviceId(DEVICE)
                .magazineId(magazineId)
                .targetColumn(1).targetLayer(2).targetSlot(3)
                .build();

        assertSame(command, resolver.resolve(command, null));
        verify(magazineRepository, never()).findByCoordinate(1, 2, 3);
    }

    @Test
    void 按位置解析光盘ID() {
        Disc disc = mock(Disc.class);
        DiscId discId = DiscId.builder().value(20L).build();
        when(disc.getDiscId()).thenReturn(discId);
        when(discRepository.findByPosition(1, 2, 3, 4)).thenReturn(disc);

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .sourceLocation(position(1, 2, 3, 4))
                .build(), null);

        assertEquals(discId, resolved.discId());
    }

    @Test
    void 显式光盘ID优先于位置() {
        DiscId discId = DiscId.builder().value(20L).build();
        when(discRepository.getById(discId)).thenReturn(mock(Disc.class));
        CreateTaskCommand command = CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .discId(discId)
                .sourceLocation(position(1, 2, 3, 4))
                .build();

        assertSame(command, resolver.resolve(command, null));
        verify(discRepository, never()).findByPosition(1, 2, 3, 4);
    }

    @Test
    void 空盘位取盘时明确失败() {
        when(discRepository.findByPosition(1, 2, 3, 4)).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .sourceLocation(position(1, 2, 3, 4))
                .build(), null));
    }

    @Test
    void 缺少位置时明确失败() {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .build(), null));
    }

    @Test
    void 移盘缺少目标光驱时明确失败() {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .deviceId(DEVICE)
                .discId(DiscId.builder().value(20L).build())
                .build(), null));
    }

    @Test
    void 放盘使用机械手携带盘片() {
        DiscId carried = DiscId.builder().value(30L).build();
        RobotArm robot = mock(RobotArm.class);
        Device device = mock(Device.class);
        Disc disc = mock(Disc.class);
        when(device.getRobot()).thenReturn(robot);
        when(robot.getCarryingDiscId()).thenReturn(carried);
        when(discRepository.getById(carried)).thenReturn(disc);
        when(driveRepository.getById(DriveId.builder().value(2L).build())).thenReturn(mock(org.dxy.domain.model.aggregate.Drive.class));

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(DEVICE)
                .driveId(DriveId.builder().value(2L).build())
                .build(), device);

        assertEquals(carried, resolved.discId());
        assertNull(resolved.targetLocation());
    }

    @Test
    void 机械手未携带盘片时明确失败() {
        Device device = mock(Device.class);
        when(device.getRobot()).thenReturn(mock(RobotArm.class));

        assertThrows(IllegalStateException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(DEVICE)
                .driveId(DriveId.builder().value(2L).build())
                .build(), device));
    }

    @Test
    void 归还盘匣使用光盘原位() {
        DiscId carried = DiscId.builder().value(30L).build();
        RobotArm robot = mock(RobotArm.class);
        Device device = mock(Device.class);
        Disc disc = mock(Disc.class);
        Magazine magazine = mock(Magazine.class);
        MagazineId magazineId = MagazineId.builder().value(5L).build();
        DiscPosition home = position(1, 2, 3, 4);
        when(device.getRobot()).thenReturn(robot);
        when(robot.getCarryingDiscId()).thenReturn(carried);
        when(discRepository.getById(carried)).thenReturn(disc);
        when(disc.getHomeLocation()).thenReturn(new DiscLocation.InMagazineSlot(magazineId, 3));
        when(magazineRepository.getById(magazineId)).thenReturn(magazine);
        when(magazine.toPosition(3)).thenReturn(home);

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(DEVICE)
                .build(), device);

        assertEquals(carried, resolved.discId());
        assertEquals(home, resolved.targetLocation());
    }

    private DiscPosition position(int column, int layer, int slot, int discIndex) {
        return DiscPosition.builder()
                .column(column).layer(layer).slot(slot).discIndex(discIndex)
                .build();
    }
}
