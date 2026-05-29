package org.dxy.type.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/4/7 21:13
 */

@Data
@TableName("disc")
public class DiscPo {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
}
