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
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.DeviceModel;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.domain.model.vo.id.RobotId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.domain.port.DeviceExecution;
import org.dxy.domain.port.repository.DiscRepository;
import org.dxy.domain.port.repository.DeviceRepository;
import org.dxy.domain.port.repository.DriveRepository;
import org.dxy.domain.port.repository.MagazineRepository;
import org.dxy.domain.port.repository.RobotArmRepository;
import org.dxy.domain.port.repository.TaskRepository;
import org.dxy.type.constant.DiscStatus;
import org.dxy.type.constant.TaskStatus;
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

/**
 * MOVE（槽位 → 槽位）：计划由领域服务生成，应用层按完成事件逐步推进。
 */
class MoveSagaTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DeviceId DEV = DeviceId.builder().value(1L).build();
    private static final RobotId ROBOT = RobotId.builder().value(1L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final MagazineId MAG = MagazineId.builder().value(1L).build();

    @Test
    void moveSlotToSlotCompletesByPlan() {
        DiscPosition source = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        DiscPosition target = DiscPosition.builder().column(2).layer(1).slot(1).discIndex(2).build();

        Map<Long, Device> devices = new HashMap<>();
        Map<Long, RobotArm> robots = new HashMap<>();
        Map<Long, Magazine> magazines = new HashMap<>();
        Map<Long, Disc> discs = new HashMap<>();
        Map<Long, Task> tasks = new HashMap<>();

        devices.put(1L, Device.register(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600, null));
        robots.put(1L, RobotArm.create(ROBOT));
        Magazine magazine = Magazine.create(MAG, 1, 1, 1);
        magazine.occupySlot(TASK, source.discIndex(), DISC);
        magazine.pullEvents();
        magazines.put(1L, magazine);
        discs.put(10L, Disc.create(DISC, "DISC-10", source));

        DeviceRepository deviceRepo = new DeviceRepository() {
            public Device load(DeviceId id) { return devices.get(id.value()); }
            public void save(Device d) { devices.put(d.getDeviceId().value(), d); }
        };
        RobotArmRepository robotRepo = new RobotArmRepository() {
            public RobotArm getById(RobotId id) { return robots.get(id.value()); }
            public void save(RobotArm r) { robots.put(r.getRobotId().value(), r); }
        };
        MagazineRepository magazineRepo = new MagazineRepository() {
            public Magazine getById(MagazineId id) { return magazines.get(id.value()); }
            public void save(Magazine m) { magazines.put(m.getMagazineId().value(), m); }
            public List<Magazine> findAll() { return new ArrayList<>(magazines.values()); }
        };
        DriveRepository driveRepo = new DriveRepository() {
            public Drive getById(DriveId id) { return null; }
            public void save(Drive d) { }
            public List<Drive> findIdle() { return List.of(); }
        };
        DiscRepository discRepo = new DiscRepository() {
            public Disc getById(DiscId id) { return discs.get(id.value()); }
            public void save(Disc d) { discs.put(d.getDiscId().value(), d); }
            public List<Disc> findAvailable() { return new ArrayList<>(discs.values()); }
            public Disc findByPosition(int column, int layer, int slot, int discIndex) { return null; }
        };
        TaskRepository taskRepo = new TaskRepository() {
            public Optional<Task> getById(TaskId id) { return Optional.ofNullable(tasks.get(id.value())); }
            public void save(Task t) { tasks.put(t.getTaskId().value(), t); }
            public void update(Task t) { tasks.put(t.getTaskId().value(), t); }
        };
        DeviceExecution deviceExecution = new DeviceExecution() {
            public String readDeviceModel(String ip, Integer port) { return "CDL-600"; }
            public DeviceResult rotateDrum(DeviceId deviceId, Integer column) { return DeviceResult.ok(); }
            public DeviceResult openMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult closeMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult homeRobotArm(RobotId robotId) { return DeviceResult.ok(); }
            public DeviceResult clearRobotFault(RobotId robotId) { return DeviceResult.ok(); }
            public DeviceResult clearDriveFault(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult pickDisc(RobotId robotId, DiscId discId, DiscPosition source) { return DeviceResult.ok(); }
            public DeviceResult carryMove(RobotId robotId, Integer targetZ) { return DeviceResult.ok(); }
            public DeviceResult placeDisc(RobotId robotId, DiscId discId, org.dxy.type.constant.LocationType t, Long ref) { return DeviceResult.ok(); }
            public DeviceResult ejectTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult retractTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startBurn(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startScan(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startMigrate(DriveId driveId) { return DeviceResult.ok(); }
        };

        EventBus bus = new EventBus();
        AlarmService alarmService = new AlarmService(bus);
        SagaStateStore stateStore = new SagaStateStore();
        StateSyncPolicy stateSyncPolicy = new StateSyncPolicy(discRepo, magazineRepo, driveRepo);
        DeviceStateCommandHandler handler = new DeviceStateCommandHandler(driveRepo, robotRepo, discRepo, bus);
        CompensationPolicy compensationPolicy = new CompensationPolicy(
                taskRepo, driveRepo, deviceRepo, alarmService, stateStore, handler, bus);
        MoveSaga moveSaga = new MoveSaga(deviceRepo, robotRepo, magazineRepo, driveRepo, discRepo,
                taskRepo, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);

        bus.register(moveSaga);
        bus.register(compensationPolicy);

        Task task = Task.createMove(TASK, "ORDER-1", source, target);
        task.assignDiscAndDrive(DISC, null);
        task.pullEvents();
        taskRepo.save(task);

        SagaState state = SagaState.builder()
                .taskId(TASK)
                .taskType(org.dxy.type.constant.TaskType.MOVE)
                .discId(DISC)
                .sourceLocation(source)
                .homeLocation(target)
                .build();
        moveSaga.start(state);

        Task finished = taskRepo.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.SUCCESS, finished.getStatus(), "移盘任务应完成");
        assertNull(devices.get(1L).getLockOwnerTaskId(), "完成后应释放设备执行权");
        assertNull(robots.get(1L).getCarryingDiscId(), "机械手应已放盘");
        assertEquals(DISC, discs.get(10L).getDiscId());
        assertEquals(DiscStatus.IN_LIBRARY, discs.get(10L).getStatus());
        assertEquals(target, discs.get(10L).getCurrentLocation(), "光盘应到达目标槽位");
        assertEquals(DISC, magazines.get(1L).getSlots().get(target.discIndex()), "目标槽位应占用该光盘");
        assertFalse(magazines.get(1L).getSlots().containsKey(source.discIndex()), "源槽位应释放");
    }
}
