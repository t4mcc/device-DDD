package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.BucketUseCase;
import org.dxy.domain.command.bucket.CreateBucketCommand;
import org.dxy.domain.exception.DomainException;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.port.repository.BucketRepository;
import org.dxy.domain.port.repository.IdGenerator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 文件桶配置用例：桶名全局唯一且创建后不可修改，桶不允许删除。
 */
@Component
@RequiredArgsConstructor
public class BucketUseCaseImpl implements BucketUseCase {

    private final BucketRepository bucketRepository;
    private final IdGenerator idGenerator;

    @Override
    @Transactional
    public BucketId create(CreateBucketCommand command) {
        BucketName bucketName = BucketName.of(command.bucketName());
        if (bucketRepository.existsByName(bucketName)) {
            throw new DomainException("桶名已存在: " + bucketName.value());
        }
        BucketId bucketId = BucketId.builder().value(idGenerator.generateId()).build();
        bucketRepository.save(Bucket.create(bucketId, bucketName));
        return bucketId;
    }

    @Override
    public Bucket get(BucketId bucketId) {
        if (bucketId == null) {
            throw new IllegalArgumentException("缺少桶ID");
        }
        Bucket bucket = bucketRepository.getById(bucketId);
        if (bucket == null) {
            throw new IllegalArgumentException("文件桶不存在: " + bucketId.value());
        }
        return bucket;
    }

    @Override
    public List<Bucket> list() {
        return bucketRepository.list();
    }
}
