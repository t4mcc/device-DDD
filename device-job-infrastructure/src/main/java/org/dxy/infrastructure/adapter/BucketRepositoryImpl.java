package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.port.repository.BucketRepository;
import org.dxy.infrastructure.converter.BucketConverter;
import org.dxy.infrastructure.dao.service.BucketService;
import org.dxy.type.po.BucketPO;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 仓储实现：文件桶。
 */
@Repository
@RequiredArgsConstructor
public class BucketRepositoryImpl
        extends AbstractRepository<Bucket, BucketId, BucketPO, BucketService>
        implements BucketRepository {

    private final BucketService service;
    private final BucketConverter converter;

    @Override
    protected BucketService service() { return service; }

    @Override
    protected BucketPO toPO(Bucket bucket) { return converter.toPO(bucket); }

    @Override
    protected Bucket toDomain(BucketPO po) { return converter.toDomain(po); }

    @Override
    protected Long toDatabaseId(BucketId bucketId) { return bucketId.value(); }

    @Override
    public Bucket getById(BucketId bucketId) {
        if (bucketId == null) {
            return null;
        }
        return converter.toDomain(service.getById(bucketId.value()));
    }

    @Override
    public Bucket getOneByName(BucketName bucketName) {
        if (bucketName == null) {
            return null;
        }
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BucketPO::getBucketName, bucketName.value());
        return converter.toDomain(service.getOne(wrapper));
    }

    @Override
    public boolean existsByName(BucketName bucketName) {
        if (bucketName == null) {
            return false;
        }
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BucketPO::getBucketName, bucketName.value());
        return service.count(wrapper) > 0;
    }

    @Override
    public List<Bucket> list() {
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(BucketPO::getId);
        return service.list(wrapper).stream().map(converter::toDomain).toList();
    }

    @Override
    public List<Bucket> listByIds(Collection<BucketId> bucketIds) {
        if (bucketIds.isEmpty()) {
            return List.of();
        }
        return service.listByIds(bucketIds.stream().map(BucketId::value).toList()).stream()
                .map(converter::toDomain)
                .toList();
    }

    @Override
    public boolean existsById(BucketId bucketId) {
        return bucketId != null && service.getById(bucketId.value()) != null;
    }

    @Override
    public long count() {
        return service.count();
    }

}
