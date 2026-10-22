package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessQueryService;
import org.dxy.type.dto.process.ProcessQueryRequest;
import org.dxy.type.dto.process.RunningProcessQueryRequest;
import org.dxy.type.vo.ProcessInstanceView;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 流程实例只读查询（运维/排障用，不提供手动推进）。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/process")
public class ProcessQueryController {

    private final ProcessQueryService queryService;

    @PostMapping("/query")
    public R<ProcessInstanceView> query(@RequestBody ProcessQueryRequest request) {
        if (request.taskId() == null) {
            return R.fail("缺少 taskId");
        }
        return R.ok(queryService.byTaskId(request.taskId()));
    }

    @PostMapping("/query/running")
    public R<List<ProcessInstanceView>> running(@RequestBody RunningProcessQueryRequest request) {
        return R.ok(queryService.runningByDevice(request.deviceId()));
    }
}
