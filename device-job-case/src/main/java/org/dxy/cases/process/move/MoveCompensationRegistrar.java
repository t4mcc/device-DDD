package org.dxy.cases.process.move;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.CompensationRegistry;
import org.springframework.stereotype.Component;

/**
 * 把 MOVE 的补偿动作注册到 CompensationRegistry。
 */
@Component
@RequiredArgsConstructor
public class MoveCompensationRegistrar {

    private final CompensationRegistry registry;
    private final MoveCompensationActions actions;

    @PostConstruct
    public void register() {
        registry.register(MoveProcessAction.OPEN_SOURCE.name(), actions::closeSource);
        registry.register(MoveProcessAction.PICK_DISC.name(), actions::returnToSource);
        registry.register(MoveProcessAction.CARRY_TO_TARGET.name(), actions::carryBackToSource);
        registry.register(MoveProcessAction.EJECT_TRAY.name(), actions::retractTray);
        registry.register(MoveProcessAction.PLACE_DISC.name(), actions::recoverFromDrive);
    }
}
