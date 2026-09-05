package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartMigrateUseCase;
import org.dxy.application.port.in.query.GetMigrateStatusUseCase;
import org.dxy.type.dto.device.GetMigrateStatusInput;
import org.dxy.type.dto.device.MigrateResult;
import org.dxy.type.dto.device.StartMigrateRequest;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/migrates")
public class MigrateController {

    private final StartMigrateUseCase startMigrateUseCase;
    private final GetMigrateStatusUseCase getMigrateStatusUseCase;

    @PostMapping
    public R<MigrateResult> startMigrate(@RequestBody StartMigrateRequest request) {
        try {
            return R.ok(startMigrateUseCase.execute(request));
        } catch (Exception e) {
            log.error("start migrate failed", e);
            return R.fail(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public R<MigrateResult> getMigrateStatus(@PathVariable Long id) {
        try {
            return R.ok(getMigrateStatusUseCase.execute(
                    GetMigrateStatusInput.builder().migrateId(id).build()));
        } catch (Exception e) {
            log.error("get migrate status failed", e);
            return R.fail(e.getMessage());
        }
    }
}
