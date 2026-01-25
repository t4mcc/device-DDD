package org.dxy.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.CreateTaskDto;
import org.dxy.api.dto.R;
import org.dxy.application.service.TaskApplicationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 23:04
 */
@RestController
@RequiredArgsConstructor
public class TaskController {

    private final TaskApplicationService taskApplicationService;

    @PostMapping("/createTask")
    public R createTask(@RequestBody CreateTaskDto dto) {
        try {
            taskApplicationService.createTask(dto);
            return R.ok();
        } catch (Exception e) {
            return R.fail();
        }
    }
}
