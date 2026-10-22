package org.dxy.cases.process.transfer;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.dxy.cases.process.CompensationRegistry;
import org.springframework.stereotype.Component;

/**
 * 把 Transfer 的补偿动作注册到 CompensationRegistry。
 */
@Component
@RequiredArgsConstructor
public class TransferCompensationRegistrar {

    private final CompensationRegistry registry;
    private final TransferCompensationActions actions;

    @PostConstruct
    public void register() {
        registry.register(TransferProcessAction.OPEN_SOURCE.name(), actions::closeSource);
        registry.register(TransferProcessAction.PICK_DISC.name(), actions::returnToSource);
        registry.register(TransferProcessAction.CARRY_TO_DRIVE.name(), actions::carryBackToSource);
        registry.register(TransferProcessAction.EJECT_TRAY_LOAD.name(), actions::retractTray);
        registry.register(TransferProcessAction.PLACE_TO_DRIVE.name(), actions::recoverFromDrive);
        registry.register(TransferProcessAction.OPEN_HOME.name(), actions::closeHome);
        registry.register(TransferProcessAction.EJECT_TRAY_RETURN.name(), actions::retractTray);
    }
}
