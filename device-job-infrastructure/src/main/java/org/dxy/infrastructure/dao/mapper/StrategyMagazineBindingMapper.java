package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.dxy.type.po.StrategyMagazineBindingPO;

import java.util.Collection;

public interface StrategyMagazineBindingMapper extends BaseMapper<StrategyMagazineBindingPO> {

    @Delete("<script>DELETE FROM strategy_magazine_binding WHERE strategy_id IN "
            + "<foreach collection='strategyIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int deletePhysicallyByStrategyIds(@Param("strategyIds") Collection<Long> strategyIds);
}
