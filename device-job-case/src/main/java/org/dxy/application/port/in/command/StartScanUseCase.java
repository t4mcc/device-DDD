package org.dxy.application.port.in.command;

import org.dxy.type.dto.device.ScanResult;

public interface StartScanUseCase {
    ScanResult execute();
}
