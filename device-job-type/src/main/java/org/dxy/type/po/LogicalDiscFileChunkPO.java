package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件块（FileBlock）持久化对象；表名沿用 logical_disc_file_chunk。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("logical_disc_file_chunk")
public class LogicalDiscFileChunkPO extends BasePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long logicalDiscFileId;

    /** 文件块所属逻辑盘；一个文件的块可分布在多个逻辑盘 */
    private Long logicalDiscId;

    private Long chunkId;

    private Long chunkSize;

    private String chunkPath;

    /** 逻辑盘实际占用空间（字节，64KB 对齐） */
    private Long allocatedSize;

    /** 逻辑盘起始地址 */
    private Long logicalOffset;

    private Integer sequenceNo;

}
