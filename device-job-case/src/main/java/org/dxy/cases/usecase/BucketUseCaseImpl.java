package org.dxy.cases.usecase;

import lombok.RequiredArgsConstructor;
import org.dxy.cases.port.in.command.BucketUseCase;
import org.dxy.domain.command.bucket.CreateBucketCommand;
import org.dxy.domain.model.aggregate.Bucket;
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
        String bucketName = command.bucketName();
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("桶名不能为空");
        }
        String normalized = bucketName.trim();
        if (bucketRepository.existsByName(normalized)) {
            throw new IllegalArgumentException("桶名已存在: " + normalized);
        }
        BucketId bucketId = BucketId.builder().value(idGenerator.generateId()).build();
        bucketRepository.save(Bucket.create(bucketId, normalized));
        return bucketId;
    }

    @Override
    public Bucket get(BucketId bucketId) {
        if (bucketId == null) {
            throw new IllegalArgumentException("缺少桶ID");
        }
        return bucketRepository.findById(bucketId)
                .orElseThrow(() -> new IllegalArgumentException("文件桶不存在: " + bucketId.value()));
    }

    @Override
    public List<Bucket> list() {
        return bucketRepository.findAll();
    }
}
