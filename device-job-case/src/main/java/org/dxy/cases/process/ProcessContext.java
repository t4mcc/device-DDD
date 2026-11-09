package org.dxy.cases.process;

import org.dxy.domain.model.aggregate.ProcessInstance;

import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.TaskId;

import java.util.Map;

/**
 * 流程动作的上下文视图：把 ProcessInstance.context 的弱类型 Map
 * 收敛为类型化读取，避免动作里到处做类型转换。
 */
public class ProcessContext {

    private final ProcessInstance instance;

    public ProcessContext(ProcessInstance instance) {
        this.instance = instance;
    }

    public ProcessInstance instance() {
        return instance;
    }

    public Long processId() {
        return instance.getProcessId();
    }

    public TaskId taskId() {
        return instance.getProcessId() == null ? null : TaskId.builder().value(instance.getProcessId()).build();
    }

    public Long deviceIdRaw() {
        return longValue("deviceId");
    }

    public DeviceId deviceId() {
        Long id = deviceIdRaw();
        return id == null ? null : DeviceId.builder().value(id).build();
    }

    public Long discIdRaw() {
        return longValue("discId");
    }

    public DiscId discId() {
        Long id = discIdRaw();
        return id == null ? null : DiscId.builder().value(id).build();
    }

    public Long driveIdRaw() {
        return longValue("driveId");
    }

    public DriveId driveId() {
        Long id = driveIdRaw();
        return id == null ? null : DriveId.builder().value(id).build();
    }

    public Long logicalDiscIdRaw() {
        return longValue("logicalDiscId");
    }

    public LogicalDiscId logicalDiscId() {
        Long id = logicalDiscIdRaw();
        return id == null ? null : LogicalDiscId.builder().value(id).build();
    }

    public DiscPosition sourceLocation() {
        return position("sourceLocation");
    }

    public DiscPosition homeLocation() {
        return position("homeLocation");
    }

    public MigrateReturnMode migrateReturnMode() {
        String value = stringValue("migrateReturnMode");
        return value == null ? MigrateReturnMode.RETURN_DISC : MigrateReturnMode.valueOf(value);
    }

    public boolean discAlreadyInDrive() {
        Object value = instance.getContext().get("discAlreadyInDrive");
        return value instanceof Boolean b ? b : Boolean.parseBoolean(String.valueOf(value));
    }

    public String stringValue(String key) {
        Object value = instance.getContext().get(key);
        return value == null ? null : value.toString();
    }

    public Long longValue(String key) {
        Object value = instance.getContext().get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** 位置以 "column,layer,slot,discIndex" 持久化。 */
    public DiscPosition position(String key) {
        String text = stringValue(key);
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] parts = text.split(",");
        if (parts.length != 4) {
            return null;
        }
        try {
            return new DiscPosition(
                    Integer.parseInt(parts[0].trim()),
                    Integer.parseInt(parts[1].trim()),
                    Integer.parseInt(parts[2].trim()),
                    Integer.parseInt(parts[3].trim()));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static String formatPosition(DiscPosition position) {
        if (position == null) {
            return null;
        }
        return position.column() + "," + position.layer() + ","
                + position.magazineSlot() + "," + position.discSlot();
    }

    public Map<String, Object> snapshot() {
        return new java.util.HashMap<>(instance.getContext());
    }
}
