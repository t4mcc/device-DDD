package org.dxy.cases.process.scan;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 扫描归还阶段。
 */
@Component
@RequiredArgsConstructor
public class ScanReturnProcess {

    private final ScanProcessActions actions;

    public void returnHome(ProcessContext context, ProcessGuard guard) {
        actions.ejectTrayReturn(context);
        guard.check();
        actions.pickFromDrive(context);
        guard.check();
        actions.retractTrayReturn(context);
        guard.check();
        actions.rotateHome(context);
        guard.check();
        actions.openHome(context);
        guard.check();
        actions.carryHome(context);
        guard.check();
        actions.placeHome(context);
        guard.check();
        actions.closeHome(context);
        guard.check();
    }
}
