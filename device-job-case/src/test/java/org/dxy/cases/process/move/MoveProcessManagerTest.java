package org.dxy.cases.process.move;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.policy.CompensationPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.CompensationRegistry;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessRepository;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.cases.saga.InMemorySagaStateRepository;
import org.dxy.cases.saga.SagaState;
import org.dxy.cases.saga.SagaStateStore;
import org.dxy.cases.saga.SagaStatus;
import org.dxy.domain.event.device.DrumRotatedEvent;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.CarryTarget;
import org.dxy.domain.model.vo.DiscLocation;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MOVE（装盘）：Process Manager 驱动状态机，CompensationPolicy 负责逆序补偿。
 */
class MoveProcessManagerTest {

    private static final TaskId TASK = TaskId.builder().value(100L).build();
    private static final DiscPosition SOURCE =
            DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();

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
        assertNull(f.processStateStore.get(TASK.value()), "完成后流程实例应删除");
    }

    @Test
    void loadSkipsRotateWhenAlreadyAligned() {
        Fixture f = new Fixture(false);
        Device device = f.devices.get(1L);
        device.rotateDrum(TASK, SOURCE.column());
        device.pullEvents();

        f.runLoad();

        assertEquals(TaskStatus.SUCCESS, f.taskRepository.getById(TASK).orElseThrow().getStatus());
        assertEquals(0, f.rotateEvents.count, "已对准时不应再发布 DrumRotatedEvent");
    }

    @Test
    void loadFailsWhenTargetDriveOccupied() {
        Fixture f = new Fixture(false);
        DiscId occupying = DiscId.builder().value(99L).build();
        f.discs.put(occupying.value(), Disc.create(occupying, "DISC-99",
                new DiscLocation.InDrive(DRIVE)));
        f.drives.put(DRIVE.value(), Drive.load(DRIVE, 1L, DriveStatus.IDLE, occupying, TrayState.RETRACTED));

        f.runLoad();

        Task failed = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.FAILED, failed.getStatus(), "目标光驱占用应标记任务失败");
        assertEquals("MOVE_PLAN_INVALID", failed.getErrorCode());
        assertNull(f.processStateStore.get(TASK.value()), "规划期失败不应创建流程实例");
        assertEquals(DiscStatus.IN_LIBRARY, f.discs.get(10L).getStatus(), "源盘不应被移动");
    }

    @Test
    void carryFailureTriggersReverseCompensation() {
        Fixture f = new Fixture(true);
        f.runLoad();

        Task failed = f.taskRepository.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.FAILED, failed.getStatus(), "动作失败应标记任务失败");
        assertTrue(failed.getErrorReason().contains("PLC timeout"), "应保留失败原因");
        assertNull(f.devices.get(1L).getLockOwnerTaskId(), "失败后应释放执行权");
        assertNull(f.devices.get(1L).getRobot().getCarryingDiscId(), "补偿后机械手不应携盘");
        assertEquals(DiscStatus.IN_LIBRARY, f.discs.get(10L).getStatus(), "补偿应把光盘送回盘匣");
        assertEquals(DISC(), f.magazines.get(1L).getSlots().get(SOURCE.discIndex()), "源槽位应恢复占用");
        assertNull(f.drives.get(DRIVE.value()).getCurrentDiscId(), "光驱不应有盘");

        ProcessInstance instance = f.processStateStore.get(TASK.value());
        assertNotNull(instance);
        assertEquals(ProcessStatus.FAILED, instance.getStatus(), "补偿成功应落为 FAILED");
        assertTrue(instance.getCompensationLog().size() >= 2, "应记录已完成的补偿动作");
    }

    private static DiscId DISC() {
        return DiscId.builder().value(10L).build();
    }

    private static class RotateCounter {
        private int count;

        @Subscribe
        public void on(DrumRotatedEvent event) {
            count++;
        }
    }

    private static class Fixture {
        final Map<Long, Device> devices = new HashMap<>();
        final Map<Long, Magazine> magazines = new HashMap<>();
        final Map<Long, Disc> discs = new HashMap<>();
        final Map<Long, Drive> drives = new HashMap<>();
        final Map<Long, Task> tasks = new HashMap<>();
        final RotateCounter rotateEvents = new RotateCounter();

        final TaskRepository taskRepository;
        final ProcessStateStore processStateStore;
        final MoveProcessManager moveProcessManager;
        final DeviceId deviceId;

        Fixture(boolean failOnCarry) {
            deviceId = DeviceId.builder().value(1L).build();
            MagazineId magId = MagazineId.builder().value(1L).build();
            DiscId discId = DISC();

            devices.put(1L, Device.register(deviceId, "127.0.0.1", 9000, DeviceModel.CDL_600));
            Magazine source = Magazine.create(magId, SOURCE.column(), SOURCE.layer(), SOURCE.slot());
            source.occupySlot(TASK, SOURCE.discIndex(), discId);
            source.pullEvents();
            magazines.put(1L, source);
            drives.put(DRIVE.value(), Drive.create(DRIVE, 1L));
            discs.put(10L, Disc.create(discId, "DISC-10",
                    new DiscLocation.InMagazineSlot(magId, SOURCE.discIndex())));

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
                public DeviceResult rotateDrum(DeviceId id, Integer column) { return DeviceResult.ok(); }
                public DeviceResult openMagazine(MagazineId id) { return DeviceResult.ok(); }
                public DeviceResult closeMagazine(MagazineId id) { return DeviceResult.ok(); }
                public DeviceResult homeRobotArm(DeviceId id) { return DeviceResult.ok(); }
                public DeviceResult clearRobotFault(DeviceId id) { return DeviceResult.ok(); }
                public DeviceResult clearDriveFault(DriveId id) { return DeviceResult.ok(); }
                public DeviceResult pickDisc(DeviceId id, DiscId disc, DiscPosition source) { return DeviceResult.ok(); }
                public DeviceResult carryMove(DeviceId id, CarryTarget target) {
                    if (failOnCarry && target.isDrive()) {
                        throw new IllegalStateException("PLC timeout");
                    }
                    return DeviceResult.ok();
                }
                public DeviceResult placeDisc(DeviceId id, DiscId disc,
                                              org.dxy.type.constant.LocationType type, Long ref) {
                    return DeviceResult.ok();
                }
                public DeviceResult ejectTray(DriveId id) { return DeviceResult.ok(); }
                public DeviceResult retractTray(DriveId id) { return DeviceResult.ok(); }
                public DeviceResult startBurn(DriveId id) { return DeviceResult.ok(); }
                public DeviceResult startScan(DriveId id) { return DeviceResult.ok(); }
                public DeviceResult startMigrate(DriveId id) { return DeviceResult.ok(); }
            };

            EventBus bus = new EventBus();
            AlarmService alarmService = new AlarmService(bus);
            SagaStateStore sagaStateStore = new SagaStateStore(new InMemorySagaStateRepository());
            StateSyncPolicy stateSyncPolicy = new StateSyncPolicy(discRepo, magazineRepo, driveRepo);
            DeviceStateCommandHandler handler = new DeviceStateCommandHandler(driveRepo, deviceRepo, discRepo, bus);

            CompensationRegistry registry = new CompensationRegistry();
            MoveCompensationActions compensationActions = new MoveCompensationActions(
                    deviceRepo, magazineRepo, driveRepo, discRepo, deviceExecution, stateSyncPolicy, bus);
            new MoveCompensationRegistrar(registry, compensationActions).register();

            CompensationPolicy compensationPolicy = new CompensationPolicy(
                    taskRepository, driveRepo, deviceRepo, alarmService, sagaStateStore, handler, bus, registry);
            MoveProcessActions actions = new MoveProcessActions(
                    deviceRepo, magazineRepo, driveRepo, discRepo, deviceExecution, stateSyncPolicy, bus);
            MoveProcessDefinition definition = new MoveProcessDefinition(actions, deviceRepo);

            processStateStore = new ProcessStateStore(new InMemoryProcessRepository());
            moveProcessManager = new MoveProcessManager(processStateStore, compensationPolicy, bus, definition,
                    deviceRepo, magazineRepo, driveRepo, discRepo, taskRepository);

            bus.register(moveProcessManager);
            bus.register(compensationPolicy);
            bus.register(rotateEvents);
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
                    .status(SagaStatus.RUNNING)
                    .build();
            moveProcessManager.start(state);
        }
    }

    private static class InMemoryProcessRepository implements ProcessRepository {
        private final Map<Long, ProcessInstance> instances = new HashMap<>();

        @Override
        public void save(ProcessInstance instance) {
            instances.put(instance.getProcessId(), instance);
        }

        @Override
        public ProcessInstance load(Long processId) {
            return instances.get(processId);
        }

        @Override
        public void delete(Long processId) {
            instances.remove(processId);
        }

        @Override
        public List<ProcessInstance> findRunning() {
            return instances.values().stream()
                    .filter(i -> i.getStatus() == ProcessStatus.RUNNING)
                    .toList();
        }
    }
}
