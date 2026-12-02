package org.dxy.cases.process.scan;

import org.springframework.stereotype.Component;

/**
 * 翻盘阶段占位：当前设备无翻盘器时由扫描流程跳过。
 */
@Component
public class FlipProcess {

    public boolean required(boolean doubleSided, boolean faceUp) {
        return doubleSided && !faceUp;
    }
}
