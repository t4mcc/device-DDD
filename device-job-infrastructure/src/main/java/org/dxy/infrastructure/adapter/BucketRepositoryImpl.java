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

/**
 * 仓储实现：文件桶。
 */
@Repository
@RequiredArgsConstructor
public class BucketRepositoryImpl implements BucketRepository {

    private final BucketMapper mapper;
    private final BucketConverter converter;

    @Override
    public Bucket getById(BucketId bucketId) {
        if (bucketId == null) {
            return null;
        }
        return converter.toDomain(mapper.selectById(bucketId.value()));
    }

    @Override
    public Bucket getOneByName(BucketName bucketName) {
        if (bucketName == null) {
            return null;
        }
        LambdaQueryWrapper<BucketPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BucketPO::getBucketName, bucketName.value()).last("limit 1");
        return converter.toDomain(mapper.selectOne(wrapper));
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
    public List<Bucket> list() {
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
