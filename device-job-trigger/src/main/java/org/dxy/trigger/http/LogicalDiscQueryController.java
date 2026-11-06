package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.logicaldisc.LogicalDiscQueryService;
import org.dxy.type.vo.LogicalDiscVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 逻辑盘只读查询接口。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/logical-discs")
public class LogicalDiscQueryController {

    private final LogicalDiscQueryService queryService;

    @GetMapping("/{logicalDiscId}")
    public R<LogicalDiscVO> detail(@PathVariable Long logicalDiscId) {
        LogicalDiscVO vo = queryService.getById(logicalDiscId);
        return vo == null ? R.fail("逻辑盘不存在: " + logicalDiscId) : R.ok(vo);
    }

    @GetMapping
    public R<List<LogicalDiscVO>> list(@RequestParam(required = false) String status) {
        try {
            return R.ok(queryService.list(status));
        } catch (IllegalArgumentException ex) {
            log.warn("[逻辑盘] 状态参数非法 | status={}", status);
            return R.fail("非法逻辑盘状态: " + status);
        }
    }
}
