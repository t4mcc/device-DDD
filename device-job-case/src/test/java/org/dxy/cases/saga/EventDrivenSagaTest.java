package org.dxy.cases.saga;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.RobotArm;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MotionTarget;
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
import org.dxy.type.constant.DeviceStatus;
import org.dxy.type.constant.DiscStatus;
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
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证“事件驱动”而非同步编排：只发布一个 BurnTaskCreated 事件，
 * 其余步骤由 Saga 订阅事件逐级推进，最终任务完成且执行权释放。
 */
class EventDrivenSagaTest {

    private static final DeviceId DEV = DeviceId.builder().value(1L).build();
    private static final RobotId ROBOT = RobotId.builder().value(1L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void burnFlowCompletesPurelyByEvents() {
        Map<Long, Device> devices = new HashMap<>();
        Map<Long, RobotArm> robots = new HashMap<>();
        Map<Long, Magazine> magazines = new HashMap<>();
        Map<Long, Drive> drives = new HashMap<>();
        Map<Long, Disc> discs = new HashMap<>();
        Map<Long, Task> tasks = new HashMap<>();

        DiscPosition pos = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        devices.put(1L, Device.load(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600, DeviceStatus.ONLINE, true, null, null, Drum.standard()));
        robots.put(1L, RobotArm.create(ROBOT));
        magazines.put(1L, Magazine.create(MagazineId.builder().value(1L).build(), 1, 1, 1));
        drives.put(20L, Drive.load(DRIVE, 1L, org.dxy.type.constant.DriveStatus.IDLE, null, TrayState.RETRACTED));
        discs.put(10L, Disc.create(DISC, "DISC-10", pos));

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
            public List<Drive> findIdle() {
                List<Drive> list = new ArrayList<>();
                drives.values().stream().filter(Drive::isIdle).forEach(list::add);
                return list;
            }
        };
        DiscRepository discRepo = new DiscRepository() {
            public Disc getById(DiscId id) { return discs.get(id.value()); }
            public void save(Disc d) { discs.put(d.getDiscId().value(), d); }
            public List<Disc> findAvailable() {
                List<Disc> list = new ArrayList<>();
                discs.values().stream().filter(d -> d.getStatus() == DiscStatus.IN_LIBRARY).forEach(list::add);
                return list;
            }
            public Disc findByPosition(int column, int layer, int slot, int discIndex) {
                return discs.values().stream()
                        .filter(d -> d.getCurrentLocation() != null
                                && d.getCurrentLocation().column() == column
                                && d.getCurrentLocation().layer() == layer
                                && d.getCurrentLocation().slot() == slot
                                && d.getCurrentLocation().discIndex() == discIndex)
                        .findFirst().orElse(null);
            }
        };
        TaskRepository taskRepo = new TaskRepository() {
            public Optional<Task> getById(TaskId id) { return Optional.ofNullable(tasks.get(id.value())); }
            public void save(Task t) { tasks.put(t.getTaskId().value(), t); }
            public void update(Task t) { tasks.put(t.getTaskId().value(), t); }
        };
        DeviceExecution deviceExecution = new DeviceExecution() {
            public String readDeviceModel(String ip, Integer port) { return "CDL-600"; }
            public DeviceResult rotateDrum(DeviceId deviceId, Integer column) { return DeviceResult.ok(); }
            public DeviceResult openMagazine(org.dxy.domain.model.vo.id.MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult closeMagazine(org.dxy.domain.model.vo.id.MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult homeRobotArm(RobotId robotId) { return DeviceResult.ok(); }
            public DeviceResult clearRobotFault(RobotId robotId) { return DeviceResult.ok(); }
            public DeviceResult clearDriveFault(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult pickDisc(RobotId robotId, DiscId discId, DiscPosition source) { return DeviceResult.ok(); }
            public DeviceResult carryMove(RobotId robotId, MotionTarget target) { return DeviceResult.ok(); }
            public DeviceResult placeDisc(RobotId robotId, DiscId discId, org.dxy.type.constant.LocationType t, Long ref) { return DeviceResult.ok(); }
            public DeviceResult ejectTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult retractTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startBurn(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startScan(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startMigrate(DriveId driveId) { return DeviceResult.ok(); }
        };

        EventBus bus = new EventBus();
        AlarmService alarmService = new AlarmService(bus);
        SagaStateStore stateStore = new SagaStateStore(new InMemorySagaStateRepository());
        StateSyncPolicy stateSyncPolicy = new StateSyncPolicy(discRepo, magazineRepo, driveRepo);
        org.dxy.cases.handler.DeviceStateCommandHandler deviceStateCommandHandler =
                new org.dxy.cases.handler.DeviceStateCommandHandler(driveRepo, robotRepo, discRepo, bus);
        org.dxy.cases.policy.HardwareFactPolicy hardwareFactPolicy =
                new org.dxy.cases.policy.HardwareFactPolicy(deviceStateCommandHandler);
        CompensationPolicy compensationPolicy = new CompensationPolicy(
                taskRepo, driveRepo, deviceRepo, alarmService, stateStore, deviceStateCommandHandler, bus);

        BurnSaga burnSaga = new BurnSaga(deviceRepo, robotRepo, magazineRepo, driveRepo, discRepo,
                taskRepo, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);
        ScanSaga scanSaga = new ScanSaga(deviceRepo, robotRepo, magazineRepo, driveRepo, discRepo,
                taskRepo, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);
        MigrateSaga migrateSaga = new MigrateSaga(deviceRepo, robotRepo, magazineRepo, driveRepo, discRepo,
                taskRepo, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);
        MoveSaga moveSaga = new MoveSaga(deviceRepo, robotRepo, magazineRepo, driveRepo, discRepo,
                taskRepo, deviceExecution, bus, stateSyncPolicy, compensationPolicy, stateStore);
        TaskDispatcher dispatcher = new TaskDispatcher(taskRepo, discRepo, stateStore,
                burnSaga, scanSaga, migrateSaga, moveSaga, bus);

        bus.register(burnSaga);
        bus.register(scanSaga);
        bus.register(migrateSaga);
        bus.register(moveSaga);
        bus.register(dispatcher);
        bus.register(compensationPolicy);
        bus.register(hardwareFactPolicy);

        // 仅创建任务并发布 *TaskCreated 事件
        Task task = Task.createBurn(TASK, "ORDER-1", DRIVE);
        taskRepo.save(task);
        task.pullEvents().forEach(bus::post);

        Task finished = taskRepo.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.SUCCESS, finished.getStatus(), "任务应通过事件驱动完成");
        assertEquals(DISC, finished.getDiscId());
        assertNull(devices.get(1L).getLockOwnerTaskId(), "任务终态后执行权应被释放");
        assertNull(robots.get(1L).getCarryingDiscId(), "机械手应已放盘");
        assertEquals(org.dxy.type.constant.DriveStatus.IDLE, drives.get(20L).getStatus(),
                "归还离驱后光驱应回到 IDLE（外部事实驱动）");
        org.junit.jupiter.api.Assertions.assertNotNull(robots.get(1L).getZPosition(),
                "机械手 Z 轴应由 DiscMoved 事实更新");
        assertEquals(1, devices.get(1L).getDrum().getCurrentColumn(), "转筒应已旋转到源列（对准机械手）");
    }
}
