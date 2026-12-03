package org.dxy.infrastructure.service;

import org.dxy.domain.model.vo.TaskCode;
import org.dxy.domain.port.TaskCodeGenerator;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 默认任务编码：时间戳 + 随机短码，便于对外展示。
 */
@Component
public class DefaultTaskCodeGenerator implements TaskCodeGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    public TaskCode generate() {
        String random = UUID.randomUUID().toString().replace("-", "")
                .substring(0, 6).toUpperCase();
        return new TaskCode("T" + LocalDateTime.now().format(FORMATTER) + random);
    }
}
