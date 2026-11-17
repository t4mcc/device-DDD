package org.dxy.domain.port.repository;

import java.util.Collection;
import java.util.List;

/**
 * 聚合仓储基础端口。
 *
 * <p>提供与常用持久化服务相近的实体级操作，但不引入查询构造器、分页对象等基础设施类型。
 * 条件查询和锁查询由具体聚合仓储按业务边界声明。</p>
 *
 * @param <T> 聚合根类型
 * @param <ID> 聚合标识类型
 */
public interface BaseRepository<T, ID> {

    boolean save(T entity);

    boolean saveBatch(Collection<T> entities);

    boolean update(T entity);

    boolean updateBatch(Collection<T> entities);

    /** 按标识查询；不存在时返回 {@code null}。 */
    T getById(ID id);

    List<T> listByIds(Collection<ID> ids);

    boolean existsById(ID id);

    /** 查询全部聚合。 */
    List<T> list();

    /** 统计聚合总数。 */
    long count();

    /** 按标识删除聚合。 */
    boolean removeById(ID id);

    boolean removeByIds(Collection<ID> ids);
}
