package org.dxy.infrastructure.service;

import lombok.extern.slf4j.Slf4j;
import org.dxy.domain.model.vo.id.DiscId;
import org.dxy.domain.model.vo.id.DriveId;
import org.dxy.domain.service.RobotControlService;
import org.springframework.stereotype.Service;

/**
 * @ description: 机器人服务实现
 * @ author: dxy
 * @ createTime: 2026/3/17
 */
@Slf4j
@Service
public class RobotControlServiceImpl implements RobotControlService {
    
    @Override
    public void fetchDisc(DiscId discId) {
        log.info("机器人开始取盘操作，光盘ID: {}", discId.value());
        
        // 模拟取盘操作
        try {
            Thread.sleep(1000); // 模拟1秒取盘时间
            log.info("机器人取盘完成，光盘ID: {}", discId.value());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("取盘操作被中断", e);
        }
    }
    
    @Override
    public void loadDisc(DriveId driveId) {
        log.info("机器人开始放盘操作，光驱ID: {}", driveId.value());
        
        // 模拟放盘操作
        try {
            Thread.sleep(1000); // 模拟1秒放盘时间
            log.info("机器人放盘完成，光驱ID: {}", driveId.value());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("放盘操作被中断", e);
        }
    }
    
    @Override
    public void returnDisc(DiscId discId) {
        log.info("机器人开始还盘操作，光盘ID: {}", discId.value());
        
        // 模拟还盘操作
        try {
            Thread.sleep(1000); // 模拟1秒还盘时间
            log.info("机器人还盘完成，光盘ID: {}", discId.value());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("还盘操作被中断", e);
        }
    }
}