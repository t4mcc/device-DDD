package org.dxy.infrastructure.converter;

import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.type.po.BucketPO;
import org.springframework.stereotype.Component;

/**
 * 转换器：Bucket 聚合与持久化对象。
 */
@Component
public class BucketConverter {

    public BucketPO toPO(Bucket bucket) {
        return BucketPO.builder()
                .id(bucket.getBucketId().value())
                .bucketName(bucket.getBucketName().value())
                .build();
    }

    public Bucket toDomain(BucketPO po) {
        if (po == null) {
            return null;
        }
        return Bucket.load(
                BucketId.builder().value(po.getId()).build(),
                BucketName.of(po.getBucketName())
        );
    }
}
