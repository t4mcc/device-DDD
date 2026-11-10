package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dxy.cases.port.in.command.BucketUseCase;
import org.dxy.cases.port.in.command.OperationStrategyUseCase;
import org.dxy.domain.command.bucket.CreateBucketCommand;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.type.dto.bucket.CreateBucketRequest;
import org.dxy.type.vo.BucketVO;
import org.dxy.type.vo.R;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文件桶配置接口：桶名唯一且不可修改，桶不允许删除。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/buckets")
public class BucketController {

    private final BucketUseCase useCase;
    private final OperationStrategyUseCase strategyUseCase;

    @GetMapping
    public R<List<BucketVO>> list() {
        return R.ok(useCase.list().stream().map(this::toVO).toList());
    }

    @GetMapping("/{bucketId}")
    public R<BucketVO> detail(@PathVariable Long bucketId) {
        return R.ok(toVO(useCase.get(BucketId.builder().value(bucketId).build())));
    }

    @PostMapping
    public R<Long> create(@RequestBody CreateBucketRequest request) {
        BucketId id = useCase.create(CreateBucketCommand.builder()
                .bucketName(request.bucketName())
                .build());
        return R.ok(id.value());
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handle(Exception e) {
        log.error("[文件桶] 失败", e);
        return R.fail(e.getMessage());
    }

    private BucketVO toVO(Bucket bucket) {
        Long strategyId = strategyUseCase.findByBucket(bucket.getBucketId())
                .map(strategy -> strategy.getStrategyId().value())
                .orElse(null);
        return BucketVO.builder()
                .bucketId(bucket.getBucketId().value())
                .bucketName(bucket.getBucketName().value())
                .strategyId(strategyId)
                .build();
    }
}
