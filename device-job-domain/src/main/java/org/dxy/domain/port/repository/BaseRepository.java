package org.dxy.domain.port.repository;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 聚合仓储基础端口。
 *
 * <p>提供与常用持久化服务相近的实体级操作，但不引入查询构造器、分页对象等基础设施类型。
 * 条件查询、锁查询和删除能力由具体聚合仓储按业务边界声明。</p>
 *
 * @param <T> 聚合根类型
 * @param <ID> 聚合标识类型
 */
public interface BaseRepository<T, ID> {

    void save(T entity);

    /** 批量保存；基础设施实现可覆盖为真正的批处理。 */
    default void saveBatch(Collection<T> entities) {
        requireEntities(entities).forEach(this::save);
    }

    /** 更新聚合；默认复用仓储的保存语义。 */
    default void update(T entity) {
        save(Objects.requireNonNull(entity, "聚合不能为空"));
    }

    /** 批量更新；基础设施实现可覆盖为真正的批处理。 */
    default void updateBatch(Collection<T> entities) {
        requireEntities(entities).forEach(this::update);
    }

    /** 按标识查询；不存在时返回 {@code null}。 */
    T getById(ID id);

    /** 按标识批量查询，结果不包含不存在的聚合。 */
    default List<T> listByIds(Collection<ID> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .map(this::getById)
                .filter(Objects::nonNull)
                .toList();
    }

    default boolean existsById(ID id) {
        return id != null && getById(id) != null;
    }

    private static <T> Collection<T> requireEntities(Collection<T> entities) {
        Objects.requireNonNull(entities, "聚合集合不能为空");
        if (entities.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("聚合集合不能包含空值");
        }
        return entities;
    }
}
