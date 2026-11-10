package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dxy.domain.model.aggregate.Bucket;
import org.dxy.domain.model.vo.BucketName;
import org.dxy.domain.model.vo.id.BucketId;
import org.dxy.domain.port.repository.BucketRepository;
import org.dxy.infrastructure.converter.BucketConverter;
import org.dxy.infrastructure.dao.mapper.BucketMapper;
import org.dxy.type.po.BucketPO;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 仓储实现：文件桶。
 */
@Repository
@RequiredArgsConstructor
public class BucketRepositoryImpl implements BucketRepository {

    private final BucketMapper mapper;
    private final BucketConverter converter;

    @Override
    public Optional<Bucket> findById(BucketId bucketId) {
        if (bucketId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(converter.toDomain(mapper.selectById(bucketId.value())));
    }

    @Override
    public Optional<Bucket> findByName(BucketName bucketName) {
        if (bucketName == null) {
            return Optional.empty();
        }
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BucketPO::getBucketName, bucketName.value()).last("limit 1");
        return Optional.ofNullable(converter.toDomain(mapper.selectOne(wrapper)));
    }

    @Override
    public boolean existsByName(BucketName bucketName) {
        if (bucketName == null) {
            return false;
        }
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BucketPO::getBucketName, bucketName.value());
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<Bucket> findAll() {
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(BucketPO::getId);
        return mapper.selectList(wrapper).stream().map(converter::toDomain).toList();
    }

    @Override
    public void save(Bucket bucket) {
        BucketPO po = converter.toPO(bucket);
        LocalDateTime now = LocalDateTime.now();
        po.setUpdateTime(now);
        BucketPO existing = mapper.selectById(po.getId());
        if (existing == null) {
            po.setCreateTime(now);
            mapper.insert(po);
        } else {
            po.setCreateTime(existing.getCreateTime());
            mapper.updateById(po);
        }
    }
}
