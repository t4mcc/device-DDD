package org.dxy.application.port.in.query;

import org.dxy.type.dto.device.GetMigrateStatusInput;
import org.dxy.type.dto.device.MigrateResult;

public interface GetMigrateStatusUseCase {
    MigrateResult execute(GetMigrateStatusInput input);
}
