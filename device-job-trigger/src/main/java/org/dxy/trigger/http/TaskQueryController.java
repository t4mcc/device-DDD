package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.infrastructure.service.TaskQueryService;
import org.dxy.type.vo.R;
import org.dxy.type.vo.TaskDetailVO;
import org.dxy.type.vo.TaskPageVO;
import org.dxy.type.vo.TaskSummaryVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 任务只读查询接口。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tasks")
public class TaskQueryController {

    private final TaskQueryService taskQueryService;

    @GetMapping
    public R<TaskPageVO> list(@RequestParam(required = false) String status,
                              @RequestParam(required = false) String taskType,
                              @RequestParam(required = false) Integer page,
                              @RequestParam(required = false) Integer size) {
        try {
            return R.ok(taskQueryService.list(status, taskType, page, size));
        } catch (IllegalArgumentException e) {
            log.warn("[任务查询] 参数不合法 | status={}, taskType={}, page={}, size={}, reason={}",
                    status, taskType, page, size, e.getMessage());
            return R.fail(e.getMessage());
        }
    }

    @GetMapping("/summary")
    public R<TaskSummaryVO> summary() {
        return R.ok(taskQueryService.summary());
    }

    @GetMapping("/{taskId}")
    public R<TaskDetailVO> detail(@PathVariable Long taskId) {
        TaskDetailVO detail = taskQueryService.detail(taskId);
        if (detail == null) {
            return R.fail("任务不存在: " + taskId);
        }
        return R.ok(detail);
    }
}
