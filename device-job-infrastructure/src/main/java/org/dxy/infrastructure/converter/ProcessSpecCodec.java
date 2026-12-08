package org.dxy.infrastructure.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.process.spec.BurnProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FetchProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.FlipProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.MoveProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ProcessSpec;
import org.dxy.domain.model.aggregate.process.spec.ScanProcessSpec;
import org.dxy.domain.model.vo.ProcessType;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.LogicalDiscId;
import org.dxy.type.vo.ProcessSpecVO;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 流程规格编解码：process.spec 使用带 type 的扁平 JSON。
 */
@Component
@RequiredArgsConstructor
public class ProcessSpecCodec {

    private final ObjectMapper objectMapper;

    /**
     * 编码流程规格。
     */
    public String encode(ProcessSpec spec) {
        if (spec == null) {
            return null;
        }
        ObjectNode root = objectMapper.createObjectNode();
        root.put("type", spec.type().name());
        if (spec instanceof BurnProcessSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
            putId(root, "logicalDiscId", s.logicalDiscId());
        } else if (spec instanceof ScanProcessSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
        } else if (spec instanceof MoveProcessSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "deviceId", s.deviceId());
            root.put("sourceLocation", s.sourceLocation());
            root.put("targetLocation", s.targetLocation());
        } else if (spec instanceof FetchProcessSpec s) {
            putId(root, "discId", s.discId());
            putId(root, "driveId", s.driveId());
            putId(root, "logicalDiscId", s.logicalDiscId());
        } else if (spec instanceof FlipProcessSpec s) {
            putId(root, "discId", s.discId());
            root.put("side", s.side());
        } else {
            throw new IllegalArgumentException("未知流程规格: " + spec.getClass().getName());
        }
        return root.toString();
    }

    /**
     * 按流程类型解码规格。
     */
    public ProcessSpec decode(String json, ProcessType processType) {
        if (json == null || json.isBlank() || processType == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            return switch (processType) {
                case BURN -> new BurnProcessSpec(discId(root, "discId"), driveId(root, "driveId"),
                        logicalDiscId(root, "logicalDiscId"));
                case SCAN -> new ScanProcessSpec(discId(root, "discId"), driveId(root, "driveId"));
                case MOVE -> new MoveProcessSpec(discId(root, "discId"), deviceId(root, "deviceId"),
                        text(root, "sourceLocation"), text(root, "targetLocation"));
                case FETCH -> new FetchProcessSpec(discId(root, "discId"), driveId(root, "driveId"),
                        logicalDiscId(root, "logicalDiscId"));
                case FLIP -> new FlipProcessSpec(discId(root, "discId"), text(root, "side"));
            };
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("流程规格解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 转换为查询/UI 使用的参数视图；无法解析时返回空参数。
     */
    public ProcessSpecVO toView(String json, String processType) {
        String type = processType;
        if (json == null || json.isBlank()) {
            return emptyView(type);
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root.hasNonNull("type")) {
                type = root.get("type").asText(processType);
            }
            LinkedHashMap<String, Object> params = objectMapper.convertValue(root,
                    new TypeReference<LinkedHashMap<String, Object>>() {
                    });
            params.remove("type");
            return ProcessSpecVO.builder()
                    .type(type)
                    .params(params)
                    .build();
        } catch (Exception e) {
            return emptyView(type);
        }
    }

    private ProcessSpecVO emptyView(String type) {
        return ProcessSpecVO.builder()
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

    private void putId(ObjectNode root, String name, DeviceId id) {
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

    private DeviceId deviceId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? DeviceId.builder().value(value).build() : null;
    }

    private LogicalDiscId logicalDiscId(JsonNode root, String name) {
        Long value = longValue(root, name);
        return value != null ? LogicalDiscId.builder().value(value).build() : null;
    }

    private Long longValue(JsonNode root, String name) {
        JsonNode node = root.get(name);
        return node == null || node.isNull() ? null : node.asLong();
    }

    private String text(JsonNode root, String name) {
        JsonNode node = root.get(name);
        return node == null || node.isNull() ? null : node.asText();
    }
}
