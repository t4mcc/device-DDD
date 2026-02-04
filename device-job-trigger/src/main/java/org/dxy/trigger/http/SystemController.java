package org.dxy.trigger.http;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.R;
import org.dxy.api.dto.SystemStatusDto;
import org.dxy.application.service.query.SystemStatusQueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @description 系统状态控制器
 * @author dxy
 * @createTime 2026/1/28 23:18
 */
@RestController
@RequestMapping("/system")
@RequiredArgsConstructor
public class SystemController {
    
    private final SystemStatusQueryService systemStatusQueryService;
    
    /**
     * 获取系统状态
     */
    @GetMapping("/status")
    public R<SystemStatusDto> getSystemStatus() {
        try {
            SystemStatusDto status = systemStatusQueryService.getSystemStatus();
            return R.ok("获取系统状态成功", status);
        } catch (Exception e) {
            return R.fail("获取系统状态失败: " + e.getMessage());
        }
    }
    
    /**
     * 清空所有测试数据
     */
    @GetMapping("/clear-all")
    public R<Void> clearAllData() {
        try {
            systemStatusQueryService.clearAllData();
            return R.ok("清空所有数据成功");
        } catch (Exception e) {
            return R.fail("清空数据失败: " + e.getMessage());
        }
    }


    //    /**
//     * 初始化测试数据
//     */
//    @GetMapping("/init-data")
//    public R<Void> initTestData() {
//        try {
//            // 注册一些测试资源
//            for (int i = 1; i <= 2; i++) {
//                resourceApplicationService.registerResource(
//                    RegisterResourceDto.builder()
//                        .resourceType(ResourceType.DRIVE)
//                        .build()
//                );
//
//                resourceApplicationService.registerResource(
//                    RegisterResourceDto.builder()
//                        .resourceType(ResourceType.ROBOT)
//                        .build()
//                );
//
//                resourceApplicationService.registerResource(
//                    RegisterResourceDto.builder()
//                        .resourceType(ResourceType.DISC)
//                        .build()
//                );
//            }
//
//            return R.ok("初始化测试数据成功");
//        } catch (Exception e) {
//            return R.fail("初始化测试数据失败: " + e.getMessage());
//        }
//    }
}