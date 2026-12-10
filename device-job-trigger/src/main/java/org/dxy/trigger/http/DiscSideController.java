package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.SetDiscSidesEnabledUseCase;
import org.dxy.domain.command.disc.SetDiscSidesEnabledCommand;
import org.dxy.domain.model.vo.id.DiscSideId;
import org.dxy.type.dto.device.SetDiscSidesEnabledRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 盘面操作入口：批量启用/禁用。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/disc-sides")
public class DiscSideController {

    private final SetDiscSidesEnabledUseCase setDiscSidesEnabledUseCase;

    /**
     * 批量设置盘面禁用状态。
     *
     * @param request 请求
     * @return 操作结果
     */
    @PostMapping("/enabled")
    public R<Void> setEnabled(@RequestBody SetDiscSidesEnabledRequest request) {
        if (request == null || request.sideIds() == null || request.sideIds().isEmpty()) {
            return R.fail("至少选择一个盘面");
        }
        if (request.enabled() == null) {
            return R.fail("enabled 不能为空");
        }
        try {
            setDiscSidesEnabledUseCase.execute(SetDiscSidesEnabledCommand.builder()
                    .sideIds(toDiscSideIds(request.sideIds()))
                    .enabled(request.enabled())
                    .build());
            return R.ok();
        } catch (Exception e) {
            return R.fail(e.getMessage());
        }
    }

    private List<DiscSideId> toDiscSideIds(List<Long> sideIds) {
        return sideIds.stream().map(value -> DiscSideId.builder().value(value).build()).toList();
    }
}
