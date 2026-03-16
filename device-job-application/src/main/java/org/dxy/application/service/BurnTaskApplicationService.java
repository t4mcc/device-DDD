package org.dxy.application.service;

import org.dxy.application.handler.burn.CreateBurnTaskCommandHandler;
import org.dxy.domain.command.task.CreateBurnTaskCommand;
import org.dxy.domain.model.vo.TaskId;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.springframework.stereotype.Service;

/**
 * @ description: 刻录任务应用服务
 * @ author: dxy
 * @ createTime: 2026/3/16 23:11
 */
@Service
public class BurnTaskApplicationService {
    
    private final CreateBurnTaskCommandHandler createBurnTaskCommandHandler;
    
    public BurnTaskApplicationService(CreateBurnTaskCommandHandler createBurnTaskCommandHandler) {
        this.createBurnTaskCommandHandler = createBurnTaskCommandHandler;
    }
    
    /**
     * 创建刻录任务 - 创建后会自动执行整个流程
     */
    public void createBurnTask(Long taskId, Long discId, Long driveId) {
        CreateBurnTaskCommand command = new CreateBurnTaskCommand(
                new TaskId(taskId),
                new DiscId(discId),
                new DriveId(driveId)
        );
        createBurnTaskCommandHandler.handle(command);
    }
}