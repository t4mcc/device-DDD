package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.infrastructure.service.TaskReadService;
import org.dxy.type.po.TaskReadPO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/task-groups")
public class TaskGroupController {

    private final TaskReadService taskReadService;

    @GetMapping
    public R<List<TaskReadPO>> listAll() {
        return R.ok(taskReadService.listRootNodes());
    }

    @GetMapping("/{id}")
    public R<TaskReadPO> getNode(@PathVariable Long id) {
        return R.ok(taskReadService.findById(id));
    }

    @GetMapping("/{parentId}/children")
    public R<List<TaskReadPO>> listChildren(@PathVariable Long parentId) {
        return R.ok(taskReadService.findByParentId(parentId));
    }

    @GetMapping(params = "status")
    public R<List<TaskReadPO>> listByStatus(@RequestParam String status) {
        return R.ok(taskReadService.listRootNodesByStatus(status));
    }

    @GetMapping(params = "taskType")
    public R<List<TaskReadPO>> listByType(@RequestParam String taskType) {
        return R.ok(taskReadService.listRootNodesByType(taskType));
    }
}
