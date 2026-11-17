package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 跨盘文件与逻辑盘关系；普通文件不写记录。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("file_cross_disc")
public class FileCrossDiscPO extends BasePO {

    private Long fileId;

    private Long logicalDiscId;

}
