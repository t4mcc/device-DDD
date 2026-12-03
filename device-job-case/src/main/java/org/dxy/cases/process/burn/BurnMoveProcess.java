package org.dxy.cases.process.burn;

import lombok.RequiredArgsConstructor;


import org.dxy.domain.model.aggregate.Task;
import org.springframework.stereotype.Component;

/**
 * 刻录移盘阶段：从盘匣搬到光驱并装盘。
 */
@Component
@RequiredArgsConstructor
public class BurnMoveProcess {

    private final BurnProcessActions actions;

    public void loadToDrive(Task task) {
        actions.carryToDrive(task);        actions.ejectTrayLoad(task);        actions.placeToDrive(task);        actions.retractTrayLoad(task);    }

    public void returnHome(Task task) {
        actions.ejectTrayReturn(task);        actions.pickFromDrive(task);        actions.retractTrayReturn(task);        actions.rotateHome(task);        actions.openHome(task);        actions.carryHome(task);        actions.placeHome(task);        actions.closeHome(task);    }
}
