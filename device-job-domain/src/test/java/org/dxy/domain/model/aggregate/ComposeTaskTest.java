package org.dxy.domain.model.aggregate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.constant.TaskStatus;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @ description: 综合任务（ComposeTask）单元测试
 * @ author: dxy
 */
@DisplayName("综合任务测试")
public class ComposeTaskTest {

    private TaskId taskId;
    private DeviceId deviceId;
    private List<DriveId> driveIds;
    private List<DiscId> discIds;
    private ComposeTask composeTask;

    @BeforeEach
    void setUp() {
        taskId = TaskId.of(1L);
        deviceId = DeviceId.of(100L);
        driveIds = Arrays.asList(DriveId.of(200L), DriveId.of(201L), DriveId.of(202L));
        discIds = Arrays.asList(DiscId.of(300L), DiscId.of(301L));
    }

    @Test
    @DisplayName("应该能创建新的综合任务")
    void testCreateComposeTask() {
        // Act
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Assert
        assertNotNull(composeTask);
        assertEquals(taskId, composeTask.getTaskId());
        assertEquals(TaskType.COMPOSITE, composeTask.getTaskType());
        assertEquals(TaskStatus.PENDING, composeTask.getStatus());
        assertNull(composeTask.getDeviceId());
        assertNull(composeTask.getDriveIds());
        assertNull(composeTask.getDiscIds());
        assertFalse(composeTask.isFullyEquipped());
    }

    @Test
    @DisplayName("应该能为任务添加设备、光驱列表、光盘列表信息")
    void testAddDeviceWithDrivesAndDiscs() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, driveIds, discIds);

        // Assert
        assertEquals(deviceId, composeTask.getDeviceId());
        assertEquals(driveIds, composeTask.getDriveIds());
        assertEquals(discIds, composeTask.getDiscIds());
        assertTrue(composeTask.isFullyEquipped());
        assertFalse(composeTask.pullEvents().isEmpty());
    }

    @Test
    @DisplayName("不应该能重复添加设备信息")
    void testCannotAddDeviceTwice() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveIds, discIds);

        // Act & Assert
        assertThrows(IllegalStateException.class, 
            () -> composeTask.addDevice(DeviceId.of(101L), driveIds, discIds),
            "设备已添加，当前设备ID：" + deviceId);
    }

    @Test
    @DisplayName("不应该能添加null的光驱列表")
    void testCannotAddNullDrives() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, null, discIds),
            "光驱列表不能为空");
    }

    @Test
    @DisplayName("不应该能添加空的光驱列表")
    void testCannotAddEmptyDrives() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, new ArrayList<>(), discIds),
            "光驱列表不能为空");
    }

    @Test
    @DisplayName("不应该能添加null的光盘列表")
    void testCannotAddNullDiscs() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, driveIds, null),
            "光盘列表不能为空");
    }

    @Test
    @DisplayName("不应该能添加空的光盘列表")
    void testCannotAddEmptyDiscs() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, driveIds, new ArrayList<>()),
            "光盘列表不能为空");
    }

    @Test
    @DisplayName("不应该能添加null的设备ID")
    void testCannotAddNullDevice() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(null, driveIds, discIds),
            "设备ID不能为空");
    }

    @Test
    @DisplayName("应该能完成已添加所有资源的任务")
    void testCompleteTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveIds, discIds);

        // Act
        composeTask.complete();

        // Assert
        assertEquals(TaskStatus.COMPLETED, composeTask.getStatus());
    }

    @Test
    @DisplayName("不应该能在资源不完整的情况下完成任务")
    void testCannotCompleteTaskWithoutAllResources() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.complete(),
            "必须先添加完整的设备、光驱列表、光盘列表信息");
    }

    @Test
    @DisplayName("应该能记录任务执行错误")
    void testRecordError() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        String errorCode = "DEVICE_NOT_FOUND";
        String errorReason = "指定的设备不存在";

        // Act
        composeTask.recordError(errorCode, errorReason);

        // Assert
        assertEquals(errorCode, composeTask.getErrorCode());
        assertEquals(errorReason, composeTask.getErrorReason());
        assertEquals(TaskStatus.FAILED, composeTask.getStatus());
    }

    @Test
    @DisplayName("完成后的任务不应该能修改资源")
    void testCannotModifyCompletedTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveIds, discIds);
        composeTask.complete();

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.addDevice(DeviceId.of(102L), driveIds, discIds),
            "任务已结束，无法修改");
    }

    @Test
    @DisplayName("失败的任务不应该能修改资源")
    void testCannotModifyFailedTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.recordError("ERROR_CODE", "Error reason");

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.addDevice(deviceId, driveIds, discIds),
            "任务已结束，无法修改");
    }

    @Test
    @DisplayName("isFullyEquipped 应该正确判断任务是否完整")
    void testIsFullyEquipped() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Assert - initially not equipped
        assertFalse(composeTask.isFullyEquipped());

        // Act
        composeTask.addDevice(deviceId, driveIds, discIds);

        // Assert - after adding all resources
        assertTrue(composeTask.isFullyEquipped());
    }

    @Test
    @DisplayName("DeviceAddedEvent 应该包含设备、光驱列表、光盘列表信息")
    void testDeviceAddedEventContainsAllInfo() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, driveIds, discIds);

        // Assert
        var events = composeTask.pullEvents();
        assertEquals(2, events.size()); // ComposeTaskCreatedEvent + DeviceAddedEvent
    }

    @Test
    @DisplayName("应该支持多个光驱")
    void testMultipleDrives() {
        // Arrange
        List<DriveId> multipleDrives = Arrays.asList(
            DriveId.of(200L), DriveId.of(201L), DriveId.of(202L), DriveId.of(203L)
        );
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, multipleDrives, discIds);

        // Assert
        assertEquals(4, composeTask.getDriveIds().size());
        assertEquals(multipleDrives.size(), composeTask.getDriveIds().size());
    }

    @Test
    @DisplayName("应该支持多个光盘")
    void testMultipleDiscs() {
        // Arrange
        List<DiscId> multipleDiscs = Arrays.asList(
            DiscId.of(300L), DiscId.of(301L), DiscId.of(302L)
        );
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, driveIds, multipleDiscs);

        // Assert
        assertEquals(3, composeTask.getDiscIds().size());
        assertEquals(multipleDiscs.size(), composeTask.getDiscIds().size());
    }
}
package org.dxy.domain.model.aggregate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DeviceId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.type.constant.TaskType;
import org.dxy.type.constant.TaskStatus;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @ description: 综合任务（ComposeTask）单元测试
 * @ author: dxy
 */
@DisplayName("综合任务测试")
public class ComposeTaskTest {

    private TaskId taskId;
    private DeviceId deviceId;
    private DriveId driveId;
    private DiscId discId;
    private ComposeTask composeTask;

    @BeforeEach
    void setUp() {
        taskId = TaskId.of(1L);
        deviceId = DeviceId.of(100L);
        driveId = DriveId.of(200L);
        discId = DiscId.of(300L);
    }

    @Test
    @DisplayName("应该能创建新的综合任务")
    void testCreateComposeTask() {
        // Act
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Assert
        assertNotNull(composeTask);
        assertEquals(taskId, composeTask.getTaskId());
        assertEquals(TaskType.COMPOSITE, composeTask.getTaskType());
        assertEquals(TaskStatus.PENDING, composeTask.getStatus());
        assertNull(composeTask.getDeviceId());
        assertNull(composeTask.getDriveId());
        assertNull(composeTask.getDiscId());
        assertFalse(composeTask.isFullyEquipped());
    }

    @Test
    @DisplayName("应该能同时为任务添加设备、光驱、光盘信息")
    void testAddDeviceWithDriveAndDisc() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, driveId, discId);

        // Assert
        assertEquals(deviceId, composeTask.getDeviceId());
        assertEquals(driveId, composeTask.getDriveId());
        assertEquals(discId, composeTask.getDiscId());
        assertTrue(composeTask.isFullyEquipped());
        assertFalse(composeTask.pullEvents().isEmpty());
    }

    @Test
    @DisplayName("不应该能重复添加设备信息")
    void testCannotAddDeviceTwice() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveId, discId);

        // Act & Assert
        assertThrows(IllegalStateException.class, 
            () -> composeTask.addDevice(DeviceId.of(101L), DriveId.of(201L), DiscId.of(301L)),
            "设备已添加，当前设备ID：" + deviceId);
    }

    @Test
    @DisplayName("不应该能添加null的光驱或光盘")
    void testCannotAddNullDriveOrDisc() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert - null drive
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, null, discId),
            "光驱和光盘信息不能为空");

        // Act & Assert - null disc
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, driveId, null),
            "光驱和光盘信息不能为空");

        // Act & Assert - both null
        assertThrows(IllegalArgumentException.class,
            () -> composeTask.addDevice(deviceId, null, null),
            "光驱和光盘信息不能为空");
    }

    @Test
    @DisplayName("应该能完成已添加所有资源的任务")
    void testCompleteTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveId, discId);

        // Act
        composeTask.complete();

        // Assert
        assertEquals(TaskStatus.COMPLETED, composeTask.getStatus());
    }

    @Test
    @DisplayName("不应该能在资源不完整的情况下完成任务")
    void testCannotCompleteTaskWithoutAllResources() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.complete(),
            "必须先添加完整的设备、光驱、光盘信息");
    }

    @Test
    @DisplayName("应该能记录任务执行错误")
    void testRecordError() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        String errorCode = "DEVICE_NOT_FOUND";
        String errorReason = "指定的设备不存在";

        // Act
        composeTask.recordError(errorCode, errorReason);

        // Assert
        assertEquals(errorCode, composeTask.getErrorCode());
        assertEquals(errorReason, composeTask.getErrorReason());
        assertEquals(TaskStatus.FAILED, composeTask.getStatus());
    }

    @Test
    @DisplayName("完成后的任务不应该能修改资源")
    void testCannotModifyCompletedTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.addDevice(deviceId, driveId, discId);
        composeTask.complete();

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.addDevice(DeviceId.of(102L), DriveId.of(202L), DiscId.of(302L)),
            "任务已结束，无法修改");
    }

    @Test
    @DisplayName("失败的任务不应该能修改资源")
    void testCannotModifyFailedTask() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);
        composeTask.recordError("ERROR_CODE", "Error reason");

        // Act & Assert
        assertThrows(IllegalStateException.class,
            () -> composeTask.addDevice(deviceId, driveId, discId),
            "任务已结束，无法修改");
    }

    @Test
    @DisplayName("isFullyEquipped 应该正确判断任务是否完整")
    void testIsFullyEquipped() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Assert - initially not equipped
        assertFalse(composeTask.isFullyEquipped());

        // Act
        composeTask.addDevice(deviceId, driveId, discId);

        // Assert - after adding all resources
        assertTrue(composeTask.isFullyEquipped());
    }

    @Test
    @DisplayName("DeviceAddedEvent 应该包含所有设备、光驱、光盘信息")
    void testDeviceAddedEventContainsAllInfo() {
        // Arrange
        composeTask = ComposeTask.create(taskId, TaskType.COMPOSITE);

        // Act
        composeTask.addDevice(deviceId, driveId, discId);

        // Assert
        var events = composeTask.pullEvents();
        assertEquals(2, events.size()); // ComposeTaskCreatedEvent + DeviceAddedEvent
    }
}
