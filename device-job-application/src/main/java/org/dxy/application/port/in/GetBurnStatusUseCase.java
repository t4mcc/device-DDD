package org.dxy.application.port.in;

import org.dxy.type.dto.device.BurnResult;
import org.dxy.type.dto.device.GetBurnStatusInput;

public interface GetBurnStatusUseCase {

    BurnResult execute(GetBurnStatusInput input);
}
