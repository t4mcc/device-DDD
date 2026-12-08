package org.dxy.infrastructure.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.dxy.domain.model.aggregate.spec.ScanSpec;
import org.dxy.domain.model.vo.TaskStatus;
import org.dxy.domain.model.vo.TaskType;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.infrastructure.converter.TaskSpecCodec;
import org.dxy.infrastructure.dao.service.TaskService;
import org.dxy.type.po.TaskPO;
import org.dxy.type.vo.TaskDetailVO;
import org.dxy.type.vo.TaskPageVO;
import org.dxy.type.vo.TaskSummaryVO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TaskQueryServiceTest {

    private final TaskService taskService = mock(TaskService.class);
    private final ProcessQueryService processQueryService = mock(ProcessQueryService.class);
    private final TaskSpecCodec codec = new TaskSpecCodec(new ObjectMapper());
    private final TaskQueryService queryService = new TaskQueryService(taskService, processQueryService, codec);

    private TaskPO taskPO() {
        TaskPO po = TaskPO.builder()
                .id(1L)
                .taskCode("T202612080001")
                .taskType(TaskType.SCAN.name())
                .status(TaskStatus.RUNNING.name())
                .spec(codec.encode(new ScanSpec(
                        DiscId.builder().value(20L).build(),
                        DriveId.builder().value(30L).build())))
                .build();
        po.setCreateTime(LocalDateTime.of(2026, 12, 8, 10, 0));
        return po;
    }

    @Test
    void listMapsPageAndSpec() {
        when(taskService.page(any(Page.class), any(Wrapper.class))).thenAnswer(invocation -> {
            Page<TaskPO> page = invocation.getArgument(0);
            page.setRecords(List.of(taskPO()));
            page.setTotal(1);
            return page;
        });

        TaskPageVO result = queryService.list("RUNNING", "SCAN", 2, 10);

        assertEquals(2, result.page());
        assertEquals(10, result.size());
        assertEquals(1, result.total());
        assertEquals(1, result.items().size());
        assertEquals("T202612080001", result.items().get(0).taskCode());
        assertEquals("SCAN", result.items().get(0).spec().type());
        assertEquals(20, result.items().get(0).spec().params().get("discId"));
        ArgumentCaptor<Page> captor = ArgumentCaptor.forClass(Page.class);
        verify(taskService).page(captor.capture(), any(Wrapper.class));
        assertEquals(2, captor.getValue().getCurrent());
        assertEquals(10, captor.getValue().getSize());
    }

    @Test
    void summaryCountsAllStatuses() {
        when(taskService.count()).thenReturn(10L);
        when(taskService.count(any(Wrapper.class))).thenReturn(2L, 3L, 4L, 1L, 0L);

        TaskSummaryVO summary = queryService.summary();

        assertEquals(10, summary.total());
        assertEquals(2, summary.pending());
        assertEquals(3, summary.running());
        assertEquals(4, summary.success());
        assertEquals(1, summary.failed());
        assertEquals(0, summary.cancelled());
    }

    @Test
    void detailCombinesTaskAndProcesses() {
        when(taskService.getById(1L)).thenReturn(taskPO());
        when(processQueryService.findByTaskId(1L)).thenReturn(List.of());

        TaskDetailVO detail = queryService.detail(1L);

        assertNotNull(detail);
        assertEquals("T202612080001", detail.task().taskCode());
        assertEquals("SCAN", detail.task().spec().type());
        assertEquals(0, detail.processes().size());
    }

    @Test
    void detailReturnsNullWhenTaskMissing() {
        when(taskService.getById(99L)).thenReturn(null);

        assertNull(queryService.detail(99L));
    }

    @Test
    void emptySpecStillReturnsView() {
        TaskPO po = TaskPO.builder()
                .id(2L)
                .taskType(TaskType.HOME_DRUM.name())
                .status(TaskStatus.PENDING.name())
                .build();
        when(taskService.getById(2L)).thenReturn(po);

        TaskDetailVO detail = queryService.detail(2L);

        assertNotNull(detail);
        assertEquals("HOME_DRUM", detail.task().spec().type());
        assertEquals(0, detail.task().spec().params().size());
    }

    @Test
    void invalidStatusIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> queryService.list("UNKNOWN_STATUS", null, 1, 20));
    }

    @Test
    void invalidPageIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> queryService.list(null, null, 0, 20));
        assertThrows(IllegalArgumentException.class,
                () -> queryService.list(null, null, 1, 101));
    }
}
