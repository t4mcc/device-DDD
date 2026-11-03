package org.dxy.cases.usecase;

import org.dxy.domain.command.task.CreateTaskCommand;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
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
import org.dxy.domain.model.vo.TaskType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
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
    void 显式盘匣ID通过校验() {
        MagazineId magazineId = MagazineId.builder().value(9L).build();
        when(magazineRepository.getById(magazineId)).thenReturn(mock(Magazine.class));
        CreateTaskCommand command = CreateTaskCommand.builder()
                .taskType(TaskType.OPEN_MAGAZINE)
                .deviceId(DEVICE)
                .magazineId(magazineId)
                .build();

        assertSame(command, resolver.resolve(command, null));
    }

    @Test
    void 显式光盘ID通过校验() {
        DiscId discId = DiscId.builder().value(20L).build();
        when(discRepository.getById(discId)).thenReturn(mock(Disc.class));
        CreateTaskCommand command = CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .discId(discId)
                .build();

        assertSame(command, resolver.resolve(command, null));
    }

    @Test
    void 缺少光盘ID时明确失败() {
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PICK_DISC)
                .deviceId(DEVICE)
                .build(), null));
    }

    @Test
    void 移盘缺少目标光驱时明确失败() {
        when(discRepository.getById(DiscId.builder().value(20L).build())).thenReturn(mock(Disc.class));

        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .deviceId(DEVICE)
                .discId(DiscId.builder().value(20L).build())
                .build(), null));
    }

    @Test
    void 放盘使用机械手携带盘片() {
        DiscId carried = DiscId.builder().value(30L).build();
        Device device = mock(Device.class);
        Disc disc = mock(Disc.class);
        when(device.getCarriedDiscId()).thenReturn(carried);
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
        when(device.getCarriedDiscId()).thenReturn(null);

        assertThrows(IllegalStateException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(DEVICE)
                .driveId(DriveId.builder().value(2L).build())
                .build(), device));
    }

    @Test
    void 归还盘匣使用光盘原位() {
        DiscId carried = DiscId.builder().value(30L).build();
        Device device = mock(Device.class);
        Disc disc = mock(Disc.class);
        Magazine magazine = mock(Magazine.class);
        MagazineId magazineId = MagazineId.builder().value(5L).build();
        DiscPosition home = new DiscPosition(1, 2, 3, 4);
        when(device.getCarriedDiscId()).thenReturn(carried);
        when(discRepository.getById(carried)).thenReturn(disc);
        when(disc.requireHomeMagazineLocation()).thenReturn(new DiscLocation.InMagazineSlot(magazineId, 3));
        when(magazineRepository.getById(magazineId)).thenReturn(magazine);
        when(magazine.toPosition(3)).thenReturn(home);

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.PLACE_DISC)
                .deviceId(DEVICE)
                .build(), device);

        assertEquals(carried, resolved.discId());
        assertEquals(home, resolved.targetLocation());
    }
    @Test
    void 光驱还盘按光驱内光盘补全discId() {
        Device device = mock(Device.class);
        Drive drive = mock(Drive.class);
        Disc disc = mock(Disc.class);
        Magazine magazine = mock(Magazine.class);
        DriveId driveId = DriveId.builder().value(2L).build();
        DiscId discId = DiscId.builder().value(20L).build();
        MagazineId magazineId = MagazineId.builder().value(5L).build();
        when(device.getDeviceId()).thenReturn(DEVICE);
        when(drive.hasDisc()).thenReturn(true);
        when(drive.currentDisc()).thenReturn(discId);
        when(drive.getDriveId()).thenReturn(driveId);
        when(drive.getDeviceId()).thenReturn(DEVICE);
        when(discRepository.getById(discId)).thenReturn(disc);
        when(disc.getCurrentLocation()).thenReturn(new DiscLocation.InDrive(driveId));
        when(disc.getHomeLocation()).thenReturn(new DiscLocation.InMagazineSlot(magazineId, 3));
        when(disc.getDiscId()).thenReturn(discId);
        when(disc.getDeviceId()).thenReturn(DEVICE);
        when(magazineRepository.getById(magazineId)).thenReturn(magazine);
        when(magazine.getDeviceId()).thenReturn(DEVICE);
        when(driveRepository.getById(driveId)).thenReturn(drive);

        CreateTaskCommand resolved = resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .deviceId(DEVICE)
                .driveId(driveId)
                .build(), device);

        assertEquals(discId, resolved.discId());
    }

    @Test
    void 光驱为空时拒绝还盘() {
        Device device = mock(Device.class);
        Drive drive = mock(Drive.class);
        DriveId driveId = DriveId.builder().value(2L).build();
        when(drive.hasDisc()).thenReturn(false);
        when(driveRepository.getById(driveId)).thenReturn(drive);

        assertThrows(IllegalStateException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .deviceId(DEVICE)
                .driveId(driveId)
                .build(), device));
    }

    @Test
    void 还盘原盘匣跨设备时拒绝() {
        Device device = mock(Device.class);
        Drive drive = mock(Drive.class);
        Disc disc = mock(Disc.class);
        Magazine magazine = mock(Magazine.class);
        DriveId driveId = DriveId.builder().value(2L).build();
        DiscId discId = DiscId.builder().value(20L).build();
        MagazineId magazineId = MagazineId.builder().value(5L).build();
        when(device.getDeviceId()).thenReturn(DEVICE);
        when(drive.hasDisc()).thenReturn(true);
        when(drive.currentDisc()).thenReturn(discId);
        when(drive.getDriveId()).thenReturn(driveId);
        when(drive.getDeviceId()).thenReturn(DEVICE);
        when(discRepository.getById(discId)).thenReturn(disc);
        when(disc.getCurrentLocation()).thenReturn(new DiscLocation.InDrive(driveId));
        when(disc.getHomeLocation()).thenReturn(new DiscLocation.InMagazineSlot(magazineId, 3));
        when(disc.getDiscId()).thenReturn(discId);
        when(disc.getDeviceId()).thenReturn(DEVICE);
        when(magazineRepository.getById(magazineId)).thenReturn(magazine);
        when(magazine.getDeviceId()).thenReturn(DeviceId.builder().value(2L).build());
        when(driveRepository.getById(driveId)).thenReturn(drive);

        assertThrows(IllegalStateException.class, () -> resolver.resolve(CreateTaskCommand.builder()
                .taskType(TaskType.MOVE)
                .deviceId(DEVICE)
                .driveId(driveId)
                .build(), device));
    }
}
