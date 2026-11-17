package org.dxy.infrastructure.adapter;

import com.baomidou.mybatisplus.extension.service.IService;
import org.dxy.domain.port.repository.BaseRepository;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 聚合仓储 CRUD 适配器基类。
 *
 * <p>基础 CRUD 统一委托给 MyBatis-Plus Service，适配器不直接依赖 Mapper。</p>
 *
 * @param <T> 领域聚合类型
 * @param <ID> 领域标识类型
 * @param <P> 持久化对象类型
 * @param <S> MyBatis-Plus Service 类型
 */
public abstract class AbstractRepository<T, ID, P, S extends IService<P>>
        implements BaseRepository<T, ID> {

    protected abstract S service();

    protected abstract P toPO(T aggregate);

    protected abstract T toDomain(P po);

    protected abstract Serializable toDatabaseId(ID id);

    @Override
    public boolean save(T entity) {
        return service().saveOrUpdate(toPO(entity));
    }

    @Override
    public boolean saveBatch(Collection<T> entities) {
        return entities.isEmpty() || service().saveOrUpdateBatch(entities.stream().map(this::toPO).toList());
    }

    @Override
    public boolean update(T entity) {
        return service().updateById(toPO(entity));
    }

    @Override
    public boolean updateBatch(Collection<T> entities) {
        return entities.isEmpty() || service().updateBatchById(entities.stream().map(this::toPO).toList());
    }

    @Override
    public T getById(ID id) {
        if (id == null) {
            return null;
        }
        P po = service().getById(toDatabaseId(id));
        return po == null ? null : toDomain(po);
    }

    @Override
    public List<T> listByIds(Collection<ID> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<? extends Serializable> databaseIds = ids.stream().map(this::toDatabaseId).toList();
        return service().listByIds(databaseIds).stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsById(ID id) {
        return id != null && service().getById(toDatabaseId(id)) != null;
    }

    @Override
    public List<T> list() {
        return service().list().stream().map(this::toDomain).toList();
    }

    @Override
    public long count() {
        return service().count();
    }

    @Override
    public boolean removeById(ID id) {
        return id != null && service().removeById(toDatabaseId(id));
    }

    @Override
    public boolean removeByIds(Collection<ID> ids) {
        if (ids.isEmpty()) {
            return true;
        }
        List<? extends Serializable> databaseIds = ids.stream().map(this::toDatabaseId).toList();
        return service().removeByIds(databaseIds);
    }
}
