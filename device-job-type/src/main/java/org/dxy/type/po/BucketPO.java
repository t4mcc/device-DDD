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
@TableName("file_bucket")
public class BucketPO {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String bucketName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
