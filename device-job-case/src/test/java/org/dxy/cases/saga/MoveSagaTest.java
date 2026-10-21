package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.domain.service.MoveStep;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.DriveStatus;
import org.dxy.type.constant.TaskStatus;
import org.dxy.type.constant.TrayState;
import org.dxy.type.dto.DeviceResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MOVE（槽位 → 槽位）：计划由领域服务生成，应用层按完成事件逐步推进。
 */
class MoveSagaTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DiscPosition SOURCE =
            DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
    private static final DiscPosition TARGET =
            DiscPosition.builder().column(2).layer(1).slot(1).discIndex(2).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();

    @Test
    void moveSlotToSlotCompletesByPlan() {
        Fixture f = new Fixture(false);
        f.run();

        Task finished = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.SUCCESS, finished.getStatus(), "移盘任务应完成");
        assertNull(f.devices.get(1L).getLockOwnerTaskId(), "完成后应释放设备执行权");
        assertNull(f.devices.get(1L).getRobot().getCarryingDiscId(), "机械手应已放盘");
        assertEquals(DiscStatus.IN_LIBRARY, f.discs.get(10L).getStatus());
        assertEquals(org.dxy.domain.model.vo.DiscLocation.InMagazineSlot.class,
                f.discs.get(10L).getCurrentLocation().getClass());
        assertEquals(new org.dxy.domain.model.vo.DiscLocation.InMagazineSlot(
                        org.dxy.domain.model.vo.id.MagazineId.builder().value(2L).build(), TARGET.discIndex()),
                f.discs.get(10L).getCurrentLocation(), "光盘应到达目标槽位");
        assertEquals(DISC(), f.magazines.get(2L).getSlots().get(TARGET.discIndex()), "目标槽位应占用该光盘");
        assertFalse(f.magazines.get(1L).getSlots().containsKey(SOURCE.discIndex()), "源槽位应释放");
    }

    @Test
    void stepFailureTriggersCompensationAndReleasesLock() {
        Fixture f = new Fixture(true);
        f.run();

        Task failed = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.FAILED, failed.getStatus(), "步骤失败应标记任务失败");
        assertNull(f.devices.get(1L).getLockOwnerTaskId(), "失败后应释放设备执行权");
        SagaState state = f.stateStore.get(TASK);
        assertEquals(SagaStatus.FAILED, state.getStatus(), "Saga 状态应持久化为 FAILED");
        assertEquals(MoveStep.CARRY_TO_TARGET, state.getInFlightStep(), "应记录失败步骤");
        assertTrue(state.getLastError().contains("PLC timeout"), "应记录失败原因");
    }

    @Test
    void loadSlotToDriveCompletesByPlan() {
        Fixture f = new Fixture(false);
        f.runLoad();

        Task finished = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.SUCCESS, finished.getStatus(), "装盘任务应完成");
        assertNull(f.devices.get(1L).getLockOwnerTaskId(), "完成后应释放设备执行权");
        assertNull(f.devices.get(1L).getRobot().getCarryingDiscId(), "机械手应已放盘");
        assertEquals(DiscStatus.IN_DRIVE, f.discs.get(10L).getStatus(), "光盘应进入光驱");
        assertEquals(DISC(), f.drives.get(DRIVE.value()).getCurrentDiscId(), "光驱应登记光盘");
        assertEquals(TrayState.RETRACTED, f.drives.get(DRIVE.value()).getTrayState(), "光驱抽片应收回");
        assertFalse(f.magazines.get(1L).getSlots().containsKey(SOURCE.discIndex()), "源槽位应释放");
    }

    @Test
    void loadFailsWhenTargetDriveOccupied() {
        Fixture f = new Fixture(false);
        DiscId occupying = DiscId.builder().value(99L).build();
        f.discs.put(occupying.value(), Disc.create(occupying, "DISC-99",
                new org.dxy.domain.model.vo.DiscLocation.InDrive(DRIVE)));
        f.drives.put(DRIVE.value(), Drive.load(DRIVE, 1L, DriveStatus.IDLE, occupying, TrayState.RETRACTED));

        f.runLoad();

        Task failed = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.FAILED, failed.getStatus(), "目标光驱占用应标记任务失败");
        SagaState state = f.stateStore.get(TASK);
        assertEquals(SagaStatus.FAILED, state.getStatus(), "Saga 状态应为 FAILED");
        assertNull(state.getInFlightStep(), "规划期失败不应留下未完成步骤");
        assertTrue(state.getLastError().contains("光驱内已有光盘"), "应记录目标光驱占用原因");
        assertEquals(DiscStatus.IN_LIBRARY, f.discs.get(10L).getStatus(), "源盘不应被移动");
    }

    private static DiscId DISC() {
        return DiscId.builder().value(10L).build();
    }

    private static class Fixture {
        final Map<Long, Device> devices = new HashMap<>();
        final Map<Long, Magazine> magazines = new HashMap<>();
        final Map<Long, Disc> discs = new HashMap<>();
        final Map<Long, Drive> drives = new HashMap<>();
        final Map<Long, Task> tasks = new HashMap<>();

        final TaskRepository taskRepository;
        final SagaStateStore stateStore;
        final MoveSaga moveSaga;
        final DeviceId deviceId;

        Fixture(boolean failOnCarry) {
            deviceId = DeviceId.builder().value(1L).build();
            MagazineId magId = MagazineId.builder().value(1L).build();
            DiscId discId = DISC();

            devices.put(1L, Device.register(deviceId, "127.0.0.1", 9000, DeviceModel.CDL_600));
            Magazine sourceMagazine = Magazine.create(magId, SOURCE.column(), SOURCE.layer(), SOURCE.slot());
            sourceMagazine.occupySlot(TASK, SOURCE.discIndex(), discId);
            sourceMagazine.pullEvents();
            magazines.put(1L, sourceMagazine);
            Magazine targetMagazine = Magazine.create(
                    MagazineId.builder().value(2L).build(), TARGET.column(), TARGET.layer(), TARGET.slot());
            magazines.put(2L, targetMagazine);
            discs.put(10L, Disc.create(discId, "DISC-10",
                    new org.dxy.domain.model.vo.DiscLocation.InMagazineSlot(magId, SOURCE.discIndex())));
            drives.put(DRIVE.value(), Drive.create(DRIVE, 1L));

            DeviceRepository deviceRepo = new DeviceRepository() {
                public Device load(DeviceId id) { return devices.get(id.value()); }
                public void save(Device d) { devices.put(d.getDeviceId().value(), d); }
            };
            MagazineRepository magazineRepo = new MagazineRepository() {
                public Magazine getById(MagazineId id) { return magazines.get(id.value()); }
                public Magazine findByCoordinate(int column, int layer, int slot) {
                    return magazines.values().stream()
                            .filter(m -> m.getColumn() != null && m.getColumn() == column
                                    && m.getLayer() != null && m.getLayer() == layer
                                    && m.getMagazineNo() != null && m.getMagazineNo() == slot)
                            .findFirst().orElse(null);
                }
                public void save(Magazine m) { magazines.put(m.getMagazineId().value(), m); }
                public List<Magazine> findAll() { return new ArrayList<>(magazines.values()); }
            };
            DriveRepository driveRepo = new DriveRepository() {
                public Drive getById(DriveId id) { return drives.get(id.value()); }
                public void save(Drive d) { drives.put(d.getDriveId().value(), d); }
                public List<Drive> findIdle() { return new ArrayList<>(drives.values()); }
            };
            DiscRepository discRepo = new DiscRepository() {
                public Disc getById(DiscId id) { return discs.get(id.value()); }
                public void save(Disc d) { discs.put(d.getDiscId().value(), d); }
                public List<Disc> findAvailable() { return new ArrayList<>(discs.values()); }
                public Disc findByPosition(int column, int layer, int slot, int discIndex) { return null; }
            };
            taskRepository = new TaskRepository() {
                public Optional<Task> getById(TaskId id) { return Optional.ofNullable(tasks.get(id.value())); }
                public void save(Task t) { tasks.put(t.getTaskId().value(), t); }
                public void update(Task t) { tasks.put(t.getTaskId().value(), t); }
            };
            DeviceExecution deviceExecution = new DeviceExecution() {
                public String readDeviceModel(String ip, Integer port) { return "CDL-600"; }
                public DeviceResult rotateDrum(DeviceId deviceId, Integer column) { return DeviceResult.ok(); }
                public DeviceResult openMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
                public DeviceResult closeMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
                public DeviceResult homeRobotArm(DeviceId deviceId) { return DeviceResult.ok(); }
                public DeviceResult clearRobotFault(DeviceId deviceId) { return DeviceResult.ok(); }
                public DeviceResult clearDriveFault(DriveId driveId) { return DeviceResult.ok(); }
                public DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source) { return DeviceResult.ok(); }
                public DeviceResult carryMove(DeviceId deviceId, CarryTarget target) {
                    if (failOnCarry) {
                        throw new IllegalStateException("PLC timeout");
                    }
                    return DeviceResult.ok();
                }
                public DeviceResult placeDisc(DeviceId deviceId, DiscId discId, org.dxy.type.constant.LocationType t, Long ref) { return DeviceResult.ok(); }
                public DeviceResult ejectTray(DriveId driveId) { return DeviceResult.ok(); }
                public DeviceResult retractTray(DriveId driveId) { return DeviceResult.ok(); }
                public DeviceResult startBurn(DriveId driveId) { return DeviceResult.ok(); }
                public DeviceResult startScan(DriveId driveId) { return DeviceResult.ok(); }
                public DeviceResult startMigrate(DriveId driveId) { return DeviceResult.ok(); }
            };

            EventBus bus = new EventBus();
            AlarmService alarmService = new AlarmService(bus);
            stateStore = new SagaStateStore(new InMemorySagaStateRepository());
            StateSyncPolicy stateSyncPolicy = new StateSyncPolicy(discRepo, magazineRepo, driveRepo);
            DeviceStateCommandHandler handler = new DeviceStateCommandHandler(driveRepo, deviceRepo, discRepo, bus);
            CompensationPolicy compensationPolicy = new CompensationPolicy(
                    taskRepository, driveRepo, deviceRepo, alarmService, stateStore, handler, bus);
            moveSaga = new MoveSaga(deviceRepo, magazineRepo, driveRepo, discRepo,
                    taskRepository, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);

            bus.register(moveSaga);
            bus.register(compensationPolicy);
        }

        void run() {
            Task task = Task.builder()
                    .taskId(TASK)
                    .taskType(org.dxy.type.constant.TaskType.MOVE)
                    .discId(DISC())
                    .targetLocation(TARGET)
                    .status(TaskStatus.RUNNING)
                    .build();
            task.pullEvents();
            taskRepository.save(task);

            SagaState state = SagaState.builder()
                    .taskId(TASK)
                    .taskType(org.dxy.type.constant.TaskType.MOVE)
                    .deviceId(deviceId)
                    .discId(DISC())
                    .sourceLocation(SOURCE)
                    .homeLocation(TARGET)
                    .build();
            moveSaga.start(state);
        }

        void runLoad() {
            Task task = Task.createMove(TASK, "ORDER-1", DISC(), DRIVE);
            task.pullEvents();
            taskRepository.save(task);

            SagaState state = SagaState.builder()
                    .taskId(TASK)
                    .taskType(org.dxy.type.constant.TaskType.MOVE)
                    .deviceId(deviceId)
                    .discId(DISC())
                    .driveId(DRIVE)
                    .sourceLocation(SOURCE)
                    .homeLocation(null)
                    .build();
            moveSaga.start(state);
        }
    }
}
