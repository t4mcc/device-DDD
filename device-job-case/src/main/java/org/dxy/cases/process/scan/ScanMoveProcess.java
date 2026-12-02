package org.dxy.cases.process.scan;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 扫描移盘阶段：从盘匣搬到光驱并装盘。
 */
@Component
@RequiredArgsConstructor
public class ScanMoveProcess {

    private final ScanProcessActions actions;

    public void loadToDrive(ProcessContext context, ProcessGuard guard) {
        actions.carryToDrive(context);
        guard.check();
        actions.ejectTrayLoad(context);
        guard.check();
        actions.placeToDrive(context);
        guard.check();
        actions.retractTrayLoad(context);
        guard.check();
    }
}
