package org.dxy.trigger.http;

import org.dxy.application.service.BurnTaskApplicationService;
import org.springframework.web.bind.annotation.*;

/**
 * @ description: 刻录任务控制器
 * @ author: dxy
 * @ createTime: 2026/3/16 23:12
 */
@RestController
@RequestMapping("/api/burn-task")
public class BurnTaskController {
    
    private final BurnTaskApplicationService burnTaskApplicationService;
    
    public BurnTaskController(BurnTaskApplicationService burnTaskApplicationService) {
        this.burnTaskApplicationService = burnTaskApplicationService;
    }
    
    /**
     * 创建刻录任务 - 创建后会自动执行整个刻录流程
     */
    @PostMapping("/create")
    public String createBurnTask(@RequestParam Long taskId,
                                @RequestParam Long discId, 
                                @RequestParam Long driveId) {
        burnTaskApplicationService.createBurnTask(taskId, discId, driveId);
        return "刻录任务创建成功，系统将自动执行完整的刻录流程";
    }
}