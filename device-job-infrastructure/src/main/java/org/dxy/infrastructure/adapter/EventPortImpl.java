//package org.dxy.infrastructure.adapter;
//
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.application.port.EventPort;
//import org.dxy.infrastructure.persistent.service.EventService;
//import org.springframework.stereotype.Repository;
//
///**
// * @ description:
// * @ author: dxy
// * @ createTime: 2026/2/23 11:45
// */
//@Slf4j
//@Repository
//@RequiredArgsConstructor
//public class EventPortImpl implements EventPort {
//    private final EventService eventService;
//
//    @Override
//    public long count() {
//        return eventService.count();
//    }
//
//    @Override
//    public void clearAll() {
//        eventService.remove(new LambdaQueryWrapper<>());
//    }
//}
