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
@TableName("process_record")
public class ProcessRecordPO {

    private Long id;

    private Long flowId;

    private String flowType;

    private String step;

    private String stepStatus;

    private String commandName;

    private String commandStatus;

    private String commandParams;

    private String errorCode;

    private String errorMessage;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private LocalDateTime createTime;
}
