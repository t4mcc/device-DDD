package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartBurnUseCase;
import org.dxy.application.port.in.query.GetBurnStatusUseCase;
import org.dxy.type.dto.device.BurnResult;
import org.dxy.type.dto.device.GetBurnStatusInput;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/burns")
public class BurnController {

    private final StartBurnUseCase startBurnUseCase;
    private final GetBurnStatusUseCase getBurnStatusUseCase;

    @PostMapping
    public R<BurnResult> startBurn() {
        try {
            return R.ok(startBurnUseCase.execute());
        } catch (Exception e) {
            log.error("start burn failed", e);
            return R.fail(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public R<BurnResult> getBurnStatus(@PathVariable Long id) {
        try {
            return R.ok(getBurnStatusUseCase.execute(
                    GetBurnStatusInput.builder().burnId(id).build()));
        } catch (Exception e) {
            log.error("get burn status failed", e);
            return R.fail(e.getMessage());
        }
    }
}
