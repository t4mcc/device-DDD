package org.dxy.infrastructure.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.spec.BurnSpec;
import org.dxy.domain.model.aggregate.spec.CleanSpec;
import org.dxy.domain.model.aggregate.spec.ClearDriveFaultSpec;
import org.dxy.domain.model.aggregate.spec.ClearRobotFaultSpec;
import org.dxy.domain.model.aggregate.spec.CloseMagazineSpec;
import org.dxy.domain.model.aggregate.spec.EjectTraySpec;
import org.dxy.domain.model.aggregate.spec.HomeDrumSpec;
import org.dxy.domain.model.aggregate.spec.HomeRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.InitializeSlotSpec;
import org.dxy.domain.model.aggregate.spec.MigrateSpec;
import org.dxy.domain.model.aggregate.spec.MoveRobotArmSpec;
import org.dxy.domain.model.aggregate.spec.MoveSpec;
import org.dxy.domain.model.aggregate.spec.MoveTarget;
import org.dxy.domain.model.aggregate.spec.OpenMagazineSpec;
import org.dxy.domain.model.aggregate.spec.PickDiscSpec;
import org.dxy.domain.model.aggregate.spec.PlaceDiscSpec;
import org.dxy.domain.model.aggregate.spec.RetractTraySpec;
import org.dxy.domain.model.aggregate.spec.RotateDrumSpec;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.aggregate.spec.TaskSpec;
import org.dxy.domain.model.vo.DiscPosition;
import org.dxy.domain.model.vo.MigrateReturnMode;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.FileId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.domain.model.vo.id.MagazineId;
import org.dxy.type.vo.TaskSpecVO;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务规格编解码：task.spec 使用带 type 的扁平 JSON。
 */
@Component
@RequiredArgsConstructor
public class TaskSpecCodec {

    private final ObjectMapper objectMapper;

    /**
     * 编码任务规格。
     */
    public String encode(TaskSpec spec) {
        if (spec == null) {
            return null;
        }
        ObjectNode root = objectMapper.createObjectNode();
        root.put("type", spec.type().name());
        if (spec instanceof BurnSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
            putId(root, "logicalDiscId", s.logicalDiscId());
        } else if (spec instanceof ScanSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
        } else if (spec instanceof MigrateSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
            putId(root, "logicalDiscId", s.logicalDiscId());
            if (s.returnMode() != null) {
                root.put("returnMode", s.returnMode().name());
            }
        } else if (spec instanceof MoveSpec s) {
            putId(root, "discId", s.discId());
            if (s.target() instanceof MoveTarget.ToSlot toSlot) {
                root.put("targetType", "SLOT");
                putId(root, "targetMagazineId", toSlot.magazineId());
                root.put("targetSlotIndex", toSlot.slotIndex());
            } else if (s.target() instanceof MoveTarget.ToDrive toDrive) {
                root.put("targetType", "DRIVE");
                putId(root, "targetDriveId", toDrive.driveId());
            }
        } else if (spec instanceof OpenMagazineSpec s) {
            putId(root, "magazineId", s.magazineId());
        } else if (spec instanceof CloseMagazineSpec s) {
            putId(root, "magazineId", s.magazineId());
        } else if (spec instanceof InitializeSlotSpec s) {
            putId(root, "magazineId", s.magazineId());
            root.put("targetSlot", s.slotIndex());
        } else if (spec instanceof PickDiscSpec s) {
            putId(root, "discId", s.discId());
        } else if (spec instanceof PlaceDiscSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
            if (s.targetLocation() != null) {
                root.put("targetColumn", s.targetLocation().column());
                root.put("targetLayer", s.targetLocation().layer());
                root.put("targetMagazineSlot", s.targetLocation().magazineSlot());
                root.put("targetDiscSlot", s.targetLocation().discSlot());
            }
        } else if (spec instanceof EjectTraySpec s) {
            putId(root, "driveId", s.driveId());
        } else if (spec instanceof RetractTraySpec s) {
            putId(root, "driveId", s.driveId());
        } else if (spec instanceof RotateDrumSpec s) {
            root.put("targetColumn", s.targetColumn());
        } else if (spec instanceof MoveRobotArmSpec s) {
            root.put("targetLayer", s.targetLayer());
            root.put("targetSlot", s.targetSlot());
        } else if (spec instanceof HomeDrumSpec
                || spec instanceof HomeRobotArmSpec
                || spec instanceof ClearRobotFaultSpec) {
            // 无参数任务只保留 type
        } else if (spec instanceof ClearDriveFaultSpec s) {
            putId(root, "driveId", s.driveId());
        } else if (spec instanceof CleanSpec s) {
            ArrayNode fileIds = root.putArray("fileIds");
            for (FileId fileId : s.fileIds()) {
                fileIds.add(fileId.value());
            }
        } else {
            throw new IllegalArgumentException("未知任务规格: " + spec.getClass().getName());
        }
        return root.toString();
    }

    /**
     * 按任务类型解码规格。
     */
    public TaskSpec decode(String json, TaskType taskType) {
        if (json == null || json.isBlank() || taskType == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            return switch (taskType) {
                case BURN -> new BurnSpec(discId(root, "discId"), driveId(root, "driveId"),
                        logicalDiscId(root, "logicalDiscId"));
                case SCAN -> new ScanSpec(discId(root, "discId"), driveId(root, "driveId"));
                case MIGRATE -> new MigrateSpec(discId(root, "discId"), driveId(root, "driveId"),
                        logicalDiscId(root, "logicalDiscId"), returnMode(root));
                case MOVE -> new MoveSpec(discId(root, "discId"), moveTarget(root));
                case OPEN_MAGAZINE -> new OpenMagazineSpec(magazineId(root, "magazineId"));
                case CLOSE_MAGAZINE -> new CloseMagazineSpec(magazineId(root, "magazineId"));
                case INITIALIZE_SLOT -> new InitializeSlotSpec(magazineId(root, "magazineId"),
                        integer(root, "targetSlot"));
                case PICK_DISC -> new PickDiscSpec(discId(root, "discId"));
                case PLACE_DISC -> new PlaceDiscSpec(discId(root, "discId"),
                        driveId(root, "driveId"), position(root));
                case EJECT_TRAY -> new EjectTraySpec(driveId(root, "driveId"));
                case RETRACT_TRAY -> new RetractTraySpec(driveId(root, "driveId"));
                case ROTATE_DRUM -> new RotateDrumSpec(integer(root, "targetColumn"));
                case HOME_DRUM -> new HomeDrumSpec();
                case MOVE_ROBOT_ARM -> new MoveRobotArmSpec(integer(root, "targetLayer"),
                        integer(root, "targetSlot"));
                case HOME_ROBOT_ARM -> new HomeRobotArmSpec();
                case CLEAR_ROBOT_FAULT -> new ClearRobotFaultSpec();
                case CLEAR_DRIVE_FAULT -> new ClearDriveFaultSpec(driveId(root, "driveId"));
                case CLEAN -> new CleanSpec(fileIds(root));
            };
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("任务规格解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 转换为查询/UI 使用的参数视图；无法解析时返回空参数。
     */
    public TaskSpecVO toView(String json, String taskType) {
        String type = taskType;
        if (json == null || json.isBlank()) {
            return emptyView(type);
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root.hasNonNull("type")) {
                type = root.get("type").asText(taskType);
            }
            LinkedHashMap<String, Object> params = objectMapper.convertValue(root,
                    new TypeReference<LinkedHashMap<String, Object>>() {
                    });
            params.remove("type");
            return TaskSpecVO.builder()
                    .type(type)
                    .params(params)
                    .build();
        } catch (Exception e) {
            return emptyView(type);
        }
    }

    private TaskSpecVO emptyView(String type) {
        return TaskSpecVO.builder()
                .type(type)
                .params(Map.of())
                .build();
    }

    private void putId(ObjectNode root, String name, DiscId id) {
        root.put(name, id != null ? id.value() : null);
    }

    private void putId(ObjectNode root, String name, DriveId id) {
        root.put(name, id != null ? id.value() : null);
    }

    private void putId(ObjectNode root, String name, MagazineId id) {
        root.put(name, id != null ? id.value() : null);
    }

    private void putId(ObjectNode root, String name, LogicalDiscId id) {
        root.put(name, id != null ? id.value() : null);
    }

    private DiscId discId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? DiscId.builder().value(value).build() : null;
    }

    private DriveId driveId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? DriveId.builder().value(value).build() : null;
    }

    private MagazineId magazineId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? MagazineId.builder().value(value).build() : null;
    }

    /** 解析移盘目标；兼容旧任务只有 driveId 的格式。 */
    private MoveTarget moveTarget(JsonNode root) {
        MagazineId magazineId = magazineId(root, "targetMagazineId");
        Integer slotIndex = integer(root, "targetSlotIndex");
        if (magazineId != null && slotIndex != null) {
            return new MoveTarget.ToSlot(magazineId, slotIndex);
        }
        DriveId driveId = driveId(root, "targetDriveId");
        if (driveId == null) {
            driveId = driveId(root, "driveId");
        }
        if (driveId != null) {
            return new MoveTarget.ToDrive(driveId);
        }
        throw new IllegalArgumentException("移盘任务缺少目标位置");
    }

    private LogicalDiscId logicalDiscId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? LogicalDiscId.builder().value(value).build() : null;
    }

    private Long longValue(JsonNode root, String name) {
        JsonNode node = root.get(name);
        return node == null || node.isNull() ? null : node.asLong();
    }

    private Integer integer(JsonNode root, String name) {
        JsonNode node = root.get(name);
        return node == null || node.isNull() ? null : node.asInt();
    }

    private MigrateReturnMode returnMode(JsonNode root) {
        JsonNode node = root.get("returnMode");
        if (node == null || node.isNull() || node.asText().isBlank()) {
            return MigrateReturnMode.RETURN_DISC;
        }
        return MigrateReturnMode.valueOf(node.asText());
    }

    private DiscPosition position(JsonNode root) {
        Integer column = integer(root, "targetColumn");
        Integer layer = integer(root, "targetLayer");
        Integer magazineSlot = integer(root, "targetMagazineSlot");
        Integer discSlot = integer(root, "targetDiscSlot");
        if (column == null || layer == null || magazineSlot == null || discSlot == null) {
            return null;
        }
        return new DiscPosition(column, layer, magazineSlot, discSlot);
    }

    private List<FileId> fileIds(JsonNode root) {
        JsonNode node = root.get("fileIds");
        if (node == null || node.isNull()) {
            return List.of();
        }
        if (node.isTextual()) {
            String text = node.asText();
            if (text.isBlank()) {
                return List.of();
            }
            return java.util.Arrays.stream(text.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .map(value -> FileId.builder().value(Long.parseLong(value)).build())
                    .toList();
        }
        if (node.isArray()) {
            List<FileId> result = new java.util.ArrayList<>();
            node.forEach(value -> result.add(FileId.builder().value(value.asLong()).build()));
            return result;
        }
        return List.of();
    }
}
