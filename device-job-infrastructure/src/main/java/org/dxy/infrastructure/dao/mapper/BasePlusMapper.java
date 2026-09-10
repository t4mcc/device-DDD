package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 增强版 BaseMapper 接口
 * 提供常用的扩展方法
 *
 * @param <T> 实体类型
 */
public interface BasePlusMapper<T> extends BaseMapper<T> {

    /**
     * 批量插入
     * @param entities 实体列表
     * @return 插入行数
     */
    int batchInsert(@Param("list") List<T> entities);

    /**
     * 批量更新
     * @param entities 实体列表
     * @return 更新行数
     */
    int batchUpdate(@Param("list") List<T> entities);

    /**
     * 根据条件批量删除
     * @param ids ID 列表
     * @return 删除行数
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 分页查询
     * @param page 分页参数
     * @param wrapper 条件构造器
     * @return 分页结果
     */
    IPage<T> selectPagePlus(Page<T> page, @Param("ew") com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<T> wrapper);

    /**
     * 查询所有记录
     * @param wrapper 条件构造器
     * @return 记录列表
     */
    List<T> selectListPlus(@Param("ew") com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<T> wrapper);

    /**
     * 根据 ID 列表查询
     * @param ids ID 列表
     * @return 实体列表
     */
    List<T> selectByIds(@Param("ids") List<Long> ids);
}
