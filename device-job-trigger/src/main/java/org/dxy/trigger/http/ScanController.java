package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.application.port.in.command.StartScanUseCase;
import org.dxy.application.port.in.query.GetScanStatusUseCase;
import org.dxy.type.dto.device.GetScanStatusInput;
import org.dxy.type.dto.device.ScanResult;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/scans")
public class ScanController {

    private final StartScanUseCase startScanUseCase;
    private final GetScanStatusUseCase getScanStatusUseCase;

    @PostMapping
    public R<ScanResult> startScan() {
        try {
            return R.ok(startScanUseCase.execute());
        } catch (Exception e) {
            log.error("start scan failed", e);
            return R.fail(e.getMessage());
        }
    }

    @GetMapping("/{id}")
    public R<ScanResult> getScanStatus(@PathVariable Long id) {
        try {
            return R.ok(getScanStatusUseCase.execute(
                    GetScanStatusInput.builder().scanId(id).build()));
        } catch (Exception e) {
            log.error("get scan status failed", e);
            return R.fail(e.getMessage());
        }
    }
}
