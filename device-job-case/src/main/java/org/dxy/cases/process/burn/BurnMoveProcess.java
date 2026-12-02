package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 刻录移盘阶段：从盘匣搬到光驱并装盘。
 */
@Component
@RequiredArgsConstructor
public class BurnMoveProcess {

    private final BurnProcessActions actions;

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
