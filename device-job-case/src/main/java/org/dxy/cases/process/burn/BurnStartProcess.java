package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;


import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

/**
 * 刻录启动阶段：绑定光盘、占用光驱、从盘匣取盘。
 */
@Component
@RequiredArgsConstructor
public class BurnStartProcess {

    private final BurnProcessActions actions;

    public void start(Task task) {
        actions.bindDisc(task);        actions.reserveDrive(task);        actions.rotateSource(task);        actions.openSource(task);        actions.pickDisc(task);        actions.closeSource(task);    }
}
