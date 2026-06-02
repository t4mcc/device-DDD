package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.service.DeviceTaskApplicationService;
import org.dxy.infrastructure.service.TaskQueryService;
import org.dxy.type.dto.device.CreateTaskRequest;
import org.dxy.type.dto.device.CreateTaskResult;
import org.dxy.type.po.TaskPO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/tasks")
public class TaskController {

    private final TaskQueryService taskQueryService;
    private final DeviceTaskApplicationService deviceTaskApplicationService;

    @GetMapping
    public R<List<TaskPO>> listTasks() {
        return R.ok(taskQueryService.listTasks());
    }

    @GetMapping("/{id}")
    public R<TaskPO> getTask(@PathVariable Long id) {
        return R.ok(taskQueryService.getTaskById(id));
    }

    @GetMapping(params = "status")
    public R<List<TaskPO>> listTasksByStatus(@RequestParam String status) {
        return R.ok(taskQueryService.listTasksByStatus(status));
    }

    @GetMapping(params = "taskType")
    public R<List<TaskPO>> listTasksByType(@RequestParam String taskType) {
        return R.ok(taskQueryService.listTasksByType(taskType));
    }

    @PostMapping
    public R<CreateTaskResult> createTask(@RequestBody CreateTaskRequest request) {
        try {
            return R.ok(deviceTaskApplicationService.createTask(request));
        } catch (Exception e) {
            log.error("create task failed", e);
            return R.fail(e.getMessage());
        }
    }
}
