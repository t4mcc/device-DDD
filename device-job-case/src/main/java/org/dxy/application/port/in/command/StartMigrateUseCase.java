package org.dxy.application.port.in.command;

import org.dxy.type.dto.device.MigrateResult;
import org.dxy.type.dto.device.StartMigrateRequest;

public interface StartMigrateUseCase {
    MigrateResult execute(StartMigrateRequest request);
}
