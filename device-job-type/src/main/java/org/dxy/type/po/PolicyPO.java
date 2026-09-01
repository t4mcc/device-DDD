package org.dxy.type.po;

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
@TableName("policy")
public class PolicyPO {

    private Long id;

    private Boolean returnAfterMigrate;

    private String discType;

    private String burnMode;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
