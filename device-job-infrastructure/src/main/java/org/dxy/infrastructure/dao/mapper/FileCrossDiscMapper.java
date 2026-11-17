package org.dxy.infrastructure.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.dxy.type.po.FileCrossDiscPO;

import java.util.Collection;

public interface FileCrossDiscMapper extends BaseMapper<FileCrossDiscPO> {

    @Delete("<script>DELETE FROM file_cross_disc WHERE file_id IN "
            + "<foreach collection='fileIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    int deletePhysicallyByFileIds(@Param("fileIds") Collection<Long> fileIds);
}
