package org.dxy.cases.process.scan;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 扫描结果阶段。
 */
@Component
@RequiredArgsConstructor
public class ScanProcess {

    private final ScanProcessActions actions;

    public void execute(ProcessContext context, ProcessGuard guard) {
        actions.execute(context);
        guard.check();
    }
}
