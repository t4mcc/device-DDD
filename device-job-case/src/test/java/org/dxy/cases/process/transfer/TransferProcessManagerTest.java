package org.dxy.cases.process.transfer;

import com.google.common.eventbus.EventBus;
import org.dxy.cases.alarm.AlarmService;
import org.dxy.cases.handler.DeviceStateCommandHandler;
import org.dxy.cases.policy.TaskTerminationPolicy;
import org.dxy.cases.policy.HardwareFactPolicy;
import org.dxy.cases.policy.StateSyncPolicy;
import org.dxy.cases.process.burn.BurnProcessActions;
import org.dxy.cases.process.burn.BurnProcessDefinition;
import org.dxy.cases.process.burn.BurnProcessManager;
import org.dxy.cases.process.migrate.MigrateProcessManager;
import org.dxy.cases.process.move.MoveTaskHandler;
import org.dxy.cases.process.scan.ScanProcessManager;
import org.dxy.cases.process.ProcessInstance;
import org.dxy.cases.process.ProcessRepository;
import org.dxy.cases.process.ProcessStateStore;
import org.dxy.cases.process.ProcessStatus;
import org.dxy.cases.dispatch.TaskDispatcher;
import org.dxy.domain.model.aggregate.Device;
import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.aggregate.Drive;
import org.dxy.domain.model.aggregate.Magazine;
import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.entity.Drum;
import org.dxy.domain.model.entity.RobotArm;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

/**
 * BURN锛歍askDispatcher 鈫?BurnProcessManager 鍏ㄤ簨浠堕┍鍔ㄥ畬鎴愯杞?鍒诲綍/褰掕繕銆?
 */
class TransferProcessManagerTest {

    private static final DeviceId DEV = DeviceId.builder().value(1L).build();
    private static final DiscId DISC = DiscId.builder().value(10L).build();
    private static final DriveId DRIVE = DriveId.builder().value(20L).build();
    private static final TaskId TASK = TaskId.builder().value(100L).build();

    @Test
    void burnFlowCompletesByProcessManager() {
        Map<Long, Device> devices = new HashMap<>();
        Map<Long, Magazine> magazines = new HashMap<>();
        Map<Long, Drive> drives = new HashMap<>();
        Map<Long, Disc> discs = new HashMap<>();
        Map<Long, Task> tasks = new HashMap<>();

        DiscPosition pos = DiscPosition.builder().column(1).layer(1).slot(1).discIndex(1).build();
        devices.put(1L, Device.load(DEV, "127.0.0.1", 9000, DeviceModel.CDL_600,
                DeviceStatus.ONLINE, true, null, Drum.standard(), RobotArm.create()));
        Magazine source = Magazine.create(MagazineId.builder().value(1L).build(), 1, 1, 1);
        source.occupySlot(TASK, pos.discIndex(), DISC);
        source.pullEvents();
        magazines.put(1L, source);
        drives.put(20L, Drive.load(DRIVE, 1L, org.dxy.type.constant.DriveStatus.IDLE, null, TrayState.RETRACTED));
        discs.put(10L, Disc.create(DISC, "DISC-10",
                new DiscLocation.InMagazineSlot(MagazineId.builder().value(1L).build(), pos.discIndex())));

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
            public List<Drive> findIdle() {
                return drives.values().stream().filter(Drive::isIdle).toList();
            }
        };
        DiscRepository discRepo = new DiscRepository() {
            public Disc getById(DiscId id) { return discs.get(id.value()); }
            public void save(Disc d) { discs.put(d.getDiscId().value(), d); }
            public List<Disc> findAvailable() {
                return discs.values().stream().filter(d -> d.getStatus() == DiscStatus.IN_LIBRARY).toList();
            }
            public Disc findByPosition(int column, int layer, int slot, int discIndex) {
                return discs.values().stream().filter(d -> {
                    if (!(d.getCurrentLocation() instanceof DiscLocation.InMagazineSlot s)) {
                        return false;
                    }
                    Magazine m = magazines.get(s.magazineId().value());
                    return m != null && m.getColumn() == column && m.getLayer() == layer
                            && m.getMagazineNo() == slot && s.slotIndex() == discIndex;
                }).findFirst().orElse(null);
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
            public DeviceResult openMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult closeMagazine(MagazineId magazineId) { return DeviceResult.ok(); }
            public DeviceResult homeRobotArm(DeviceId deviceId) { return DeviceResult.ok(); }
            public DeviceResult clearRobotFault(DeviceId deviceId) { return DeviceResult.ok(); }
            public DeviceResult clearDriveFault(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult pickDisc(DeviceId deviceId, DiscId discId, DiscPosition source) { return DeviceResult.ok(); }
            public DeviceResult carryMove(DeviceId deviceId, CarryTarget target) { return DeviceResult.ok(); }
            public DeviceResult placeDisc(DeviceId deviceId, DiscId discId,
                                          org.dxy.type.constant.LocationType t, Long ref) { return DeviceResult.ok(); }
            public DeviceResult ejectTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult retractTray(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startBurn(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startScan(DriveId driveId) { return DeviceResult.ok(); }
            public DeviceResult startMigrate(DriveId driveId) { return DeviceResult.ok(); }
        };

        EventBus bus = new EventBus();
        AlarmService alarmService = new AlarmService(bus);
        StateSyncPolicy stateSyncPolicy = new StateSyncPolicy(discRepo, magazineRepo, driveRepo);
        DeviceStateCommandHandler handler = new DeviceStateCommandHandler(driveRepo, deviceRepo, discRepo, bus);
        HardwareFactPolicy hardwareFactPolicy = new HardwareFactPolicy(handler);

        TaskTerminationPolicy terminationPolicy = new TaskTerminationPolicy(
                taskRepo, driveRepo, deviceRepo, alarmService, handler, bus);

        BurnProcessActions actions = new BurnProcessActions(
                deviceRepo, magazineRepo, driveRepo, discRepo, deviceExecution, stateSyncPolicy, bus);
        BurnProcessDefinition definition = new BurnProcessDefinition(actions);
        ProcessStateStore processStateStore = new ProcessStateStore(new InMemoryProcessRepository());
        BurnProcessManager burnProcessManager = new BurnProcessManager(
                processStateStore, terminationPolicy, bus, definition, taskRepo);
        TaskDispatcher dispatcher = new TaskDispatcher(taskRepo, discRepo, magazineRepo,
                mock(MoveTaskHandler.class), burnProcessManager,
                mock(ScanProcessManager.class), mock(MigrateProcessManager.class), bus);

        bus.register(burnProcessManager);
        bus.register(dispatcher);
        bus.register(terminationPolicy);
        bus.register(hardwareFactPolicy);

        Task task = Task.createBurn(TASK, "ORDER-1", DRIVE);
        task.assignExecutor(DEV);
        taskRepo.save(task);
        task.pullEvents().forEach(bus::post);

        Task finished = taskRepo.getById(TASK).orElseThrow();
        assertEquals(TaskStatus.SUCCESS, finished.getStatus(), "浠诲姟搴旂敱 PM 浜嬩欢椹卞姩瀹屾垚");
        assertEquals(DISC, finished.getDiscId());
        assertNull(devices.get(1L).getLockOwnerTaskId(), "浠诲姟缁堟€佸悗鎵ц鏉冨簲閲婃斁");
        assertNull(devices.get(1L).getRobot().getCarryingDiscId(), "机械手应已放盘");
        assertEquals(org.dxy.type.constant.DriveStatus.IDLE, drives.get(20L).getStatus(),
                "褰掕繕绂婚┍鍚庡厜椹卞簲鍥炲埌 IDLE");
        assertNotNull(devices.get(1L).getRobot().getCurrentTarget(), "鏈烘鎵嬬洰鏍囦綅缃簲鐢?DiscMoved 鏇存柊");
        assertEquals(1, devices.get(1L).getDrum().getCurrentColumn(), "杞瓛搴斿凡鍥炲埌婧愬垪");
        assertNull(processStateStore.get(TASK.value()), "瀹屾垚鍚庢祦绋嬪疄渚嬪簲鍒犻櫎");
    }

    private static class InMemoryProcessRepository implements ProcessRepository {
        private final Map<Long, ProcessInstance> instances = new HashMap<>();

        public void save(ProcessInstance instance) { instances.put(instance.getProcessId(), instance); }
        public ProcessInstance load(Long processId) { return instances.get(processId); }
        public void delete(Long processId) { instances.remove(processId); }
        public List<ProcessInstance> findRunning() {
            return instances.values().stream().filter(i -> i.getStatus() == ProcessStatus.RUNNING).toList();
        }
    }
}
