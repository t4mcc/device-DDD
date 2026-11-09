package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("logical_disc_file")
public class LogicalDiscFilePO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long logicalDiscId;

    private Long fileId;

    private Long fileSize;

    private String filePath;

    private Integer sequenceNo;

    /** 对象存储在线副本 */
    private Boolean online;

    /** 已归档到光盘 */
    private Boolean archived;

    /** 是否已发起异步清理请求 */
    private Boolean cleanupRequested;

    private LocalDateTime createTime;
}
