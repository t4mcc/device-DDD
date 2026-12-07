package org.dxy.cases.process.scan;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.SideType;
import org.springframework.stereotype.Component;

/**
 * 翻盘阶段占位：当前设备无翻盘器时由扫描流程跳过。
 * <p>只负责朝上盘面判断与事实登记，不执行硬件翻盘。</p>
 */
@Component
public class FlipProcess {

    public boolean required(Disc disc, SideType targetSide) {
        return disc != null && disc.isDoubleSided() && !disc.isFaceUp(targetSide);
    }

    public void confirmFlipped(Disc disc, SideType targetSide) {
        if (disc != null) {
            disc.confirmFlipped(targetSide);
        }
    }
}
