package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("logical_disc_file_chunk")
public class LogicalDiscFileChunkPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long logicalDiscFileId;

    private Long chunkId;

    private Long chunkSize;

    private String chunkPath;

    private Integer sequenceNo;
}
