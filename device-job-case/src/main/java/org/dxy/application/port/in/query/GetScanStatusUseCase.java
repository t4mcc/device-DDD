package org.dxy.application.port.in.query;

import org.dxy.type.dto.device.GetScanStatusInput;
import org.dxy.type.dto.device.ScanResult;

public interface GetScanStatusUseCase {
    ScanResult execute(GetScanStatusInput input);
}
