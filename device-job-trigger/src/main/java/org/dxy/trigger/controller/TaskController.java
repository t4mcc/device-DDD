package org.dxy.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.*;
import org.dxy.application.service.TaskApplicationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @description 任务控制器
 * @author dxy
 * @createTime 2026/1/25 23:04
 */
@RestController
@RequestMapping("/task")
@RequiredArgsConstructor
public class TaskController {

    private final TaskApplicationService taskApplicationService;

    @PostMapping("/create")
    public R<Void> createTask(@RequestBody CreateTaskDto dto) {
        try {
            taskApplicationService.createTask(dto);
            return R.ok("任务创建成功");
        } catch (Exception e) {
            return R.fail("任务创建失败: " + e.getMessage());
        }
    }

    @PostMapping("/schedule")
    public R<Void> scheduleTask(@RequestBody ScheduleTaskDto dto) {
        try {
            taskApplicationService.scheduleTask(dto);
            return R.ok("任务调度成功");
        } catch (Exception e) {
            return R.fail("任务调度失败: " + e.getMessage());
        }
    }

    @PostMapping("/assign")
    public R<Void> assignTask(@RequestBody AssignTaskDto dto) {
        try {
            taskApplicationService.assignTask(dto);
            return R.ok("任务分配成功");
        } catch (Exception e) {
            return R.fail("任务分配失败: " + e.getMessage());
        }
    }

    @PostMapping("/start")
    public R<Void> startTask(@RequestBody StartTaskDto dto) {
        try {
            taskApplicationService.startTask(dto);
            return R.ok("任务启动成功");
        } catch (Exception e) {
            return R.fail("任务启动失败: " + e.getMessage());
        }
    }

    @PostMapping("/finish")
    public R<Void> finishTask(@RequestBody FinishTaskDto dto) {
        try {
            taskApplicationService.finishTask(dto);
            return R.ok("任务完成成功");
        } catch (Exception e) {
            return R.fail("任务完成失败: " + e.getMessage());
        }
    }

    @PostMapping("/fail")
    public R<Void> failTask(@RequestBody FailTaskDto dto) {
        try {
            taskApplicationService.failTask(dto);
            return R.ok("任务失败标记成功");
        } catch (Exception e) {
            return R.fail("任务失败标记失败: " + e.getMessage());
        }
    }

    @PostMapping("/retry")
    public R<Void> retryTask(@RequestBody RetryTaskDto dto) {
        try {
            taskApplicationService.retryTask(dto);
            return R.ok("任务重试请求成功");
        } catch (Exception e) {
            return R.fail("任务重试请求失败: " + e.getMessage());
        }
    }

    @PostMapping("/cancel")
    public R<Void> cancelTask(@RequestBody CancelTaskDto dto) {
        try {
            taskApplicationService.cancelTask(dto);
            return R.ok("任务取消成功");
        } catch (Exception e) {
            return R.fail("任务取消失败: " + e.getMessage());
        }
    }
}
