package org.dxy.domain.model.aggregate;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.dxy.domain.model.vo.id.BucketId;

/**
 * 聚合根：文件桶。
 * <p>bucketName 是外部 S3 / JuiceFS 桶名，创建后不可修改且全局唯一；桶不允许删除。</p>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Bucket extends Aggregate {

    private BucketId bucketId;
    private String bucketName;

    public static Bucket create(BucketId bucketId, String bucketName) {
        Bucket bucket = Bucket.builder()
                .bucketId(bucketId)
                .bucketName(bucketName)
                .build();
        bucket.validate();
        return bucket;
    }

    public static Bucket load(BucketId bucketId, String bucketName) {
        Bucket bucket = Bucket.builder()
                .bucketId(bucketId)
                .bucketName(bucketName)
                .build();
        bucket.validate();
        return bucket;
    }

    private void validate() {
        if (bucketId == null) {
            throw new IllegalArgumentException("桶ID不能为空");
        }
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("桶名不能为空");
        }
    }
}
