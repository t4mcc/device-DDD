package org.dxy.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.dxy.api.dto.*;
import org.dxy.application.service.ResourceApplicationService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @description 资源控制器
 * @author dxy
 * @createTime 2026/1/25 23:04
 */
@RestController
@RequestMapping("/resource")
@RequiredArgsConstructor
public class ResourceController {

    private final ResourceApplicationService resourceApplicationService;

    @PostMapping("/register")
    public R<Void> registerResource(@RequestBody RegisterResourceDto dto) {
        try {
            resourceApplicationService.registerResource(dto);
            return R.ok("资源注册成功");
        } catch (Exception e) {
            return R.fail("资源注册失败: " + e.getMessage());
        }
    }

    @PostMapping("/remove")
    public R<Void> removeResource(@RequestBody RemoveResourceDto dto) {
        try {
            resourceApplicationService.removeResource(dto);
            return R.ok("资源移除成功");
        } catch (Exception e) {
            return R.fail("资源移除失败: " + e.getMessage());
        }
    }

    @PostMapping("/occupy")
    public R<Void> occupyResource(@RequestBody OccupyResourceDto dto) {
        try {
            resourceApplicationService.occupyResource(dto);
            return R.ok("资源占用成功");
        } catch (Exception e) {
            return R.fail("资源占用失败: " + e.getMessage());
        }
    }

    @PostMapping("/release")
    public R<Void> releaseResource(@RequestBody ReleaseResourceDto dto) {
        try {
            resourceApplicationService.releaseResource(dto);
            return R.ok("资源释放成功");
        } catch (Exception e) {
            return R.fail("资源释放失败: " + e.getMessage());
        }
    }

    @PostMapping("/fail")
    public R<Void> markResourceFailed(@RequestBody MarkResourceFailedDto dto) {
        try {
            resourceApplicationService.markResourceFailed(dto);
            return R.ok("资源故障标记成功");
        } catch (Exception e) {
            return R.fail("资源故障标记失败: " + e.getMessage());
        }
    }

    @PostMapping("/recover")
    public R<Void> recoverResource(@RequestBody RecoverResourceDto dto) {
        try {
            resourceApplicationService.recoverResource(dto);
            return R.ok("资源恢复成功");
        } catch (Exception e) {
            return R.fail("资源恢复失败: " + e.getMessage());
        }
    }
}