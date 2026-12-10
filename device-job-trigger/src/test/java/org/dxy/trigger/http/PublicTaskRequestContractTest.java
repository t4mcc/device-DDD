package org.dxy.trigger.http;

import org.dxy.type.dto.task.BurnTaskRequest;
import org.dxy.type.dto.task.CloseMagazineTaskRequest;
import org.dxy.type.dto.task.MigrateTaskRequest;
import org.dxy.type.dto.task.MoveTaskRequest;
import org.dxy.type.dto.task.OpenMagazineTaskRequest;
import org.dxy.type.dto.task.PickDiscTaskRequest;
import org.dxy.type.dto.task.PlaceDiscTaskRequest;
import org.dxy.type.dto.task.ScanTaskRequest;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 公开任务请求只暴露资源 ID，不允许出现设备物理坐标。
 */
class PublicTaskRequestContractTest {

    @Test
    void 移盘刻录扫描回迁只包含资源ID() {
        assertEquals(List.of("discId", "targetDriveId", "targetMagazineId", "targetSlotIndex"),
                components(MoveTaskRequest.class));
        assertEquals(List.of("discId", "targetDriveId"), components(BurnTaskRequest.class));
        assertEquals(List.of("discId", "targetDriveId"), components(ScanTaskRequest.class));
        assertEquals(List.of("discId", "targetDriveId"), components(MigrateTaskRequest.class));
    }

    @Test
    void 开合盘匣只包含设备与盘匣ID() {
        assertEquals(List.of("deviceId", "magazineId"), components(OpenMagazineTaskRequest.class));
        assertEquals(List.of("deviceId", "magazineId"), components(CloseMagazineTaskRequest.class));
    }

    @Test
    void 取盘只包含设备与光盘ID() {
        assertEquals(List.of("deviceId", "discId"), components(PickDiscTaskRequest.class));
    }

    @Test
    void 放盘只包含设备光盘与可选光驱ID() {
        assertEquals(List.of("deviceId", "discId", "driveId"), components(PlaceDiscTaskRequest.class));
    }

    private List<String> components(Class<? extends Record> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName())
                .toList();
    }
}
