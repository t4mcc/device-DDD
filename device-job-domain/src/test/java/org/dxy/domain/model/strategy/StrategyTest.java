package org.dxy.domain.model.strategy;

import org.dxy.domain.model.aggregate.Task;
import org.dxy.domain.model.vo.Location;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.model.vo.id.TaskId;
import org.dxy.type.constant.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StrategyTest {

    @Test
    void testAllocationCommand() {
        TaskId taskId = TaskId.builder().value(1L).build();
        DiscId discId = DiscId.builder().value(10L).build();
        DriveId driveId = DriveId.builder().value(20L).build();

        // 测试显式分配
        AllocationCommand explicitCmd = AllocationCommand.withDiscAndDrive(taskId, discId, driveId);
        assertTrue(explicitCmd.isExplicitAllocation());

        // 测试仅指定光盘
        AllocationCommand discOnlyCmd = AllocationCommand.withDiscOnly(taskId, discId);
        assertTrue(discOnlyCmd.isExplicitAllocation());

        // 测试仅指定光驱
        AllocationCommand driveOnlyCmd = AllocationCommand.withDriveOnly(taskId, driveId);
        assertTrue(driveOnlyCmd.isExplicitAllocation());

        // 测试自动发现
        AllocationCommand autoCmd = AllocationCommand.autoDiscover(taskId);
        assertFalse(autoCmd.isExplicitAllocation());
    }

    @Test
    void testAllocationResult() {
        DiscId discId = DiscId.builder().value(10L).build();
        DriveId driveId = DriveId.builder().value(20L).build();

        // 测试成功结果
        AllocationResult successResult = AllocationResult.success(discId, driveId);
        assertTrue(successResult.success());
        assertEquals(discId, successResult.discId());
        assertEquals(driveId, successResult.driveId());

        // 测试失败结果
        AllocationResult failureResult = AllocationResult.failure("ERROR_001", "测试错误");
        assertFalse(failureResult.success());
        assertEquals("ERROR_001", failureResult.errorCode());
        assertEquals("测试错误", failureResult.errorMessage());
    }
}