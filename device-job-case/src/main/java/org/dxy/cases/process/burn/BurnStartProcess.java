package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.ProcessContext;
import org.dxy.cases.process.ProcessGuard;
import org.springframework.stereotype.Component;

/**
 * 刻录启动阶段：绑定光盘、占用光驱、从盘匣取盘。
 */
@Component
@RequiredArgsConstructor
public class BurnStartProcess {

    private final BurnProcessActions actions;

    public void start(ProcessContext context, ProcessGuard guard) {
        actions.bindDisc(context);
        guard.check();
        actions.reserveDrive(context);
        guard.check();
        actions.rotateSource(context);
        guard.check();
        actions.openSource(context);
        guard.check();
        actions.pickDisc(context);
        guard.check();
        actions.closeSource(context);
        guard.check();
    }
}
