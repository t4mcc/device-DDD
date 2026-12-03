package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.infrastructure.service.ProcessQueryService;
import org.dxy.type.vo.ProcessRecordVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统一流程只读查询接口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/processes")
public class ProcessController {

    private final ProcessQueryService queryService;

    @GetMapping("/task/{taskId}")
    public R<List<ProcessRecordVO>> byTask(@PathVariable Long taskId) {
        return R.ok(queryService.findByTaskId(taskId));
    }
}
