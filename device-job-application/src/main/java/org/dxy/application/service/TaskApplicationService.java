package org.dxy.application.service;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.CreateTaskDto;
import org.dxy.application.handler.CreateTaskCommandHandler;
import org.dxy.domain.command.task.CreateTaskCommand;
import org.springframework.stereotype.Service;

/**
 * @ description:
 * @ author: dxy
 * @ createTime: 2026/1/25 22:40
 */
@Service
@RequiredArgsConstructor
public class TaskApplicationService {
    private final CreateTaskCommandHandler createTaskHandler;

    public void createTask(CreateTaskDto dto) {
        // DTO -> Command 转换，处理冗余字段，衍生数据等
        CreateTaskCommand cmd = convertDtoToCommand(dto);
        createTaskHandler.handle(cmd);
    }

    private CreateTaskCommand convertDtoToCommand(CreateTaskDto dto) {
        return null;
    }
}
