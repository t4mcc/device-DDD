package org.dxy.trigger.http;

import org.dxy.infrastructure.service.TaskQueryService;
import org.dxy.type.vo.R;
import org.dxy.type.vo.TaskDetailVO;
import org.dxy.type.vo.TaskPageVO;
import org.dxy.type.vo.TaskSummaryVO;
import org.dxy.type.vo.TaskVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TaskQueryControllerTest {

    private final TaskQueryService queryService = mock(TaskQueryService.class);
    private final TaskQueryController controller = new TaskQueryController(queryService);

    @Test
    void listReturnsPage() {
        TaskPageVO page = TaskPageVO.builder()
                .items(List.of(TaskVO.builder().taskId(1L).build()))
                .total(1)
                .page(1)
                .size(20)
                .build();
        when(queryService.list(null, null, 1, 20)).thenReturn(page);

        R<TaskPageVO> result = controller.list(null, null, 1, 20);

        assertTrue(result.isOk());
        assertSame(page, result.getData());
    }

    @Test
    void invalidQueryReturnsFailure() {
        when(queryService.list(eq("BAD"), any(), any(), any()))
                .thenThrow(new IllegalArgumentException("不支持的任务状态: BAD"));

        R<TaskPageVO> result = controller.list("BAD", null, 1, 20);

        assertFalse(result.isOk());
        assertEquals("不支持的任务状态: BAD", result.getMsg());
    }

    @Test
    void summaryReturnsCounts() {
        TaskSummaryVO summary = TaskSummaryVO.builder().total(5).running(2).build();
        when(queryService.summary()).thenReturn(summary);

        R<TaskSummaryVO> result = controller.summary();

        assertTrue(result.isOk());
        assertSame(summary, result.getData());
    }

    @Test
    void detailReturnsTaskWhenFound() {
        TaskDetailVO detail = TaskDetailVO.builder()
                .task(TaskVO.builder().taskId(1L).build())
                .processes(List.of())
                .build();
        when(queryService.detail(1L)).thenReturn(detail);

        R<TaskDetailVO> result = controller.detail(1L);

        assertTrue(result.isOk());
        assertSame(detail, result.getData());
    }

    @Test
    void detailReturnsFailureWhenMissing() {
        when(queryService.detail(99L)).thenReturn(null);

        R<TaskDetailVO> result = controller.detail(99L);

        assertFalse(result.isOk());
        assertEquals("任务不存在: 99", result.getMsg());
    }
}
