package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;


import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

/**
 * 刻录归还阶段：从光驱取盘并归还盘匣。
 */
@Component
@RequiredArgsConstructor
public class BurnReturnProcess {

    private final BurnProcessActions actions;

    public void returnHome(Task task) {
        actions.ejectTrayReturn(task);        actions.pickFromDrive(task);        actions.retractTrayReturn(task);        actions.rotateHome(task);        actions.openHome(task);        actions.carryHome(task);        actions.placeHome(task);        actions.closeHome(task);    }
}
