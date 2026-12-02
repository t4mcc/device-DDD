package org.dxy.cases.process.executor;

import org.dxy.domain.model.aggregate.Disc;
import org.dxy.domain.model.vo.DiscScanResult;
import org.springframework.stereotype.Component;

/**
 * 扫描结果事务服务：扫描结果应用与落库由扫描动作统一完成，这里保留事务收口入口。
 */
@Component
public class ScanResultTransactionService {

    public void apply(Disc disc, DiscScanResult result) {
        if (disc != null && result != null) {
            disc.applyScanResult(result);
        }
    }
}
