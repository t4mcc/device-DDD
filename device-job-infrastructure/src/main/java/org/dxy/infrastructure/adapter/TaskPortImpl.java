//package org.dxy.infrastructure.adapter;
//
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.api.po.TaskPO;
//import org.dxy.application.port.TaskPort;
//import org.dxy.domain.constant.TaskStatus;
//import org.dxy.infrastructure.persistent.service.TaskService;
//import org.springframework.stereotype.Repository;
//
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * @ description:
// * @ author: dxy
// * @ createTime: 2026/2/23 11:51
// */
//
//@Slf4j
//@Repository
//@RequiredArgsConstructor
//public class TaskPortImpl implements TaskPort {
//    private final TaskService taskService;
//
//    @Override
//    public long count() {
//        return taskService.count();
//    }
//
//    @Override
//    public Map<String, Long> countByStatus() {
//        Map<String, Long> result = new HashMap<>();
//
//        for (TaskStatus status : TaskStatus.values()) {
//            LambdaQueryWrapper<TaskPO> queryWrapper = new LambdaQueryWrapper<>();
//            queryWrapper.eq(TaskPO::getStatus, status.name());
//            long count = taskService.count(queryWrapper);
//            result.put(status.name(), count);
//        }
//
//        return result;
//    }
//
//    @Override
//    public void clearAll() {
//        taskService.remove(new LambdaQueryWrapper<>());
//    }
//}
