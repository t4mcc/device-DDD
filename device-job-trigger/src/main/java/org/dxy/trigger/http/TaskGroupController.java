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

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/task-groups")
public class TaskGroupController {

    private final TaskReadService taskReadService;

    @GetMapping
    public R<List<TaskReadPO>> listAll() {
        return R.ok(taskReadService.listAll());
    }

    @GetMapping("/{id}")
    public R<TaskReadPO> getNode(@PathVariable Long id) {
        return R.ok(taskReadService.findById(id));
    }

    @GetMapping(params = "status")
    public R<List<TaskReadPO>> listByStatus(@RequestParam String status) {
        List<TaskReadPO> roots = taskReadService.listRootNodesByStatus(status);
        List<TaskReadPO> result = new ArrayList<>(roots);
        for (TaskReadPO root : roots) {
            result.addAll(taskReadService.findByGroupId(root.getId()));
        }
        return R.ok(result);
    }

    @GetMapping(params = "taskType")
    public R<List<TaskReadPO>> listByType(@RequestParam String taskType) {
        List<TaskReadPO> roots = taskReadService.listRootNodesByType(taskType);
        List<TaskReadPO> result = new ArrayList<>(roots);
        for (TaskReadPO root : roots) {
            result.addAll(taskReadService.findByGroupId(root.getId()));
        }
        return R.ok(result);
    }
}
