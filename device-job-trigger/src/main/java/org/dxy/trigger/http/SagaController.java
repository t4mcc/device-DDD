//package org.dxy.trigger.http;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.Map;
//
///**
// * @ description: Saga流程测试控制器
// * @ author: dxy
// * @ createTime: 2026/2/27
// */
//@Slf4j
//@RestController
//@RequestMapping("/saga")
//@RequiredArgsConstructor
//public class SagaController {
//
//    private final BurnTaskSaga burnTaskSaga;
//
//    /**
//     * 启动刻录任务Saga
//     */
//    @PostMapping("/burn/start")
//    public Map<String, Object> startBurnSaga(@RequestBody Map<String, Object> request) {
//        try {
//            Long discId = Long.valueOf(request.get("discId").toString());
//            Long driveId = Long.valueOf(request.get("driveId").toString());
//
//            log.info("启动刻录Saga: discId={}, driveId={}", discId, driveId);
//
//            burnTaskSaga.start(discId, driveId);
//
//            return Map.of(
//                "ok", true,
//                "msg", "刻录任务Saga已启动",
//                "data", Map.of(
//                    "discId", discId,
//                    "driveId", driveId
//                )
//            );
//
//        } catch (Exception e) {
//            log.error("启动刻录Saga失败", e);
//            return Map.of(
//                "ok", false,
//                "msg", "启动失败: " + e.getMessage()
//            );
//        }
//    }
//
//    /**
//     * 获取Saga流程说明
//     */
//    @GetMapping("/burn/info")
//    public Map<String, Object> getBurnSagaInfo() {
//        return Map.of(
//            "ok", true,
//            "msg", "刻录任务Saga流程说明",
//            "data", Map.of(
//                "流程", "移盘 → 刻录 → 还盘",
//                "步骤1", "DiscMoveCommand → DiscMovedEvent",
//                "步骤2", "StartBurnCommand → BurnSucceededEvent/BurnFailedEvent",
//                "步骤3", "ReturnDiscCommand → DiscReturnedEvent",
//                "补偿", "如果刻录失败，自动执行还盘操作",
//                "说明", "这是一个完整的事件驱动Saga编排示例"
//            )
//        );
//    }
//}