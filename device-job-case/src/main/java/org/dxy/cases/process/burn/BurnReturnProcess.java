package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 刻录归还阶段：从光驱取盘并归还盘匣。
 */
@Component
@RequiredArgsConstructor
public class BurnReturnProcess {

    private final BurnProcessActions actions;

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
