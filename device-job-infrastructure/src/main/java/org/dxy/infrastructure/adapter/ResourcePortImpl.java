//package org.dxy.infrastructure.adapter;
//
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.api.po.ResourcePO;
//import org.dxy.application.port.ResourcePort;
//import org.dxy.domain.constant.ResourceStatus;
//import org.dxy.domain.constant.ResourceType;
//import org.dxy.infrastructure.persistent.service.ResourceService;
//import org.springframework.stereotype.Repository;
//
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * @ description:
// * @ author: dxy
// * @ createTime: 2026/2/23 11:47
// */
//@Slf4j
//@Repository
//@RequiredArgsConstructor
//public class ResourcePortImpl implements ResourcePort {
//    private final ResourceService resourceService;
//
//    @Override
//    public long count() {
//        return resourceService.count();
//    }
//
//    @Override
//    public Map<String, Long> countByStatus() {
//        Map<String, Long> result = new HashMap<>();
//
//        for (ResourceStatus status : ResourceStatus.values()) {
//            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
//            queryWrapper.eq(ResourcePO::getStatus, status.name());
//            long count = resourceService.count(queryWrapper);
//            result.put(status.name(), count);
//        }
//
//        return result;
//    }
//
//    @Override
//    public Map<String, Long> countByType() {
//        Map<String, Long> result = new HashMap<>();
//
//        for (ResourceType type : ResourceType.values()) {
//            LambdaQueryWrapper<ResourcePO> queryWrapper = new LambdaQueryWrapper<>();
//            queryWrapper.eq(ResourcePO::getResourceType, type.name())
//                       .eq(ResourcePO::getStatus, ResourceStatus.IDLE.name());
//            long count = resourceService.count(queryWrapper);
//            result.put(type.name(), count);
//        }
//        return result;
//    }
//}
