//package org.dxy.trigger.http;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.dxy.api.po.SagaPO;
//import org.dxy.infrastructure.dao.service.SagaService;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.HashMap;
//import java.util.Map;
//
///**
// * @ description: Saga流程测试控制器
// * @ author: dxy
// * @ createTime: 2026/2/27
// */
//@Slf4j
//@RestController
//@RequestMapping("/saga/test")
//@RequiredArgsConstructor
//public class SagaTestController {
//
//    private final BurnTaskSaga burnTaskSaga;
//    private final SagaService sagaService;
//
//    /**
//     * 启动刻录任务Saga测试
//     */
//    @PostMapping("/burn/start")
//    public Map<String, Object> startBurnSagaTest(@RequestBody Map<String, Object> request) {
//        try {
//            Long discId = Long.valueOf(request.get("discId").toString());
//            Long driveId = Long.valueOf(request.get("driveId").toString());
//
//            log.info("🚀 启动刻录Saga测试: discId={}, driveId={}", discId, driveId);
//
//            burnTaskSaga.start(discId, driveId);
//
//            return Map.of(
//                "ok", true,
//                "msg", "✅ 刻录任务Saga已启动，请查看控制台日志观察执行过程",
//                "data", Map.of(
//                    "discId", discId,
//                    "driveId", driveId,
//                    "流程", "移盘 → 刻录 → 还盘",
//                    "说明", "系统将自动执行三个步骤，每个步骤完成后会发布事件触发下一步"
//                )
//            );
//
//        } catch (Exception e) {
//            log.error("❌ 启动刻录Saga失败", e);
//            return Map.of(
//                "ok", false,
//                "msg", "启动失败: " + e.getMessage()
//            );
//        }
//    }
//
//    /**
//     * 查询Saga状态
//     */
//    @GetMapping("/burn/status/{taskId}")
//    public Map<String, Object> getBurnSagaStatus(@PathVariable Long taskId) {
//        try {
//            SagaPO sagaPO = sagaService.findSagaByTaskId(taskId);
//
//            if (sagaPO == null) {
//                return Map.of(
//                    "ok", false,
//                    "msg", "未找到光盘 " + taskId + " 的Saga状态"
//                );
//            }
//
//            Map<String, Object> statusData = new HashMap<>();
////            statusData.put("sagaId", state.getSagaId());
////            statusData.put("discId", state.getDiscId());
////            statusData.put("driveId", state.getDriveId());
////            statusData.put("moved", state.isMoved() ? "✅" : "⏳");
////            statusData.put("burned", state.isBurned() ? "✅" : "⏳");
////            statusData.put("returned", state.isReturned() ? "✅" : "⏳");
////            statusData.put("completed", state.isCompleted() ? "✅ 已完成" : "⏳ 进行中");
////            statusData.put("currentStep", state.getCurrentStep() != null ?
////                state.getCurrentStep().getDescription() : "已完成");
//
//            return Map.of(
//                "ok", true,
//                "msg", "Saga状态查询成功",
//                "data", statusData
//            );
//
//        } catch (Exception e) {
//            log.error("查询Saga状态失败", e);
//            return Map.of(
//                "ok", false,
//                "msg", "查询失败: " + e.getMessage()
//            );
//        }
//    }
//
//    /**
//     * 获取Saga流程说明
//     */
//    @GetMapping("/burn/info")
//    public Map<String, Object> getBurnSagaInfo() {
//        Map<String, Object> flowInfo = new HashMap<>();
//        flowInfo.put("流程名称", "刻录任务Saga");
//        flowInfo.put("流程步骤", "移盘 → 刻录 → 还盘");
//        flowInfo.put("步骤1", "📀 移盘 (DiscMoveCommand → DiscMovedEvent)");
//        flowInfo.put("步骤2", "🔥 刻录 (StartBurnCommand → BurnSucceededEvent/BurnFailedEvent)");
//        flowInfo.put("步骤3", "↩️ 还盘 (ReturnDiscCommand → DiscReturnedEvent)");
//        flowInfo.put("补偿机制", "❌ 如果刻录失败，自动执行还盘操作");
//        flowInfo.put("特点", new String[]{
//            "🎯 事件驱动：每个步骤通过事件触发下一步",
//            "🔄 异步执行：所有操作都是异步非阻塞的",
//            "🛡️ 补偿机制：失败时自动回滚",
//            "📊 状态跟踪：完整的执行状态记录",
//            "🔁 幂等性：支持重复执行"
//        });
//
//        return Map.of(
//            "ok", true,
//            "msg", "刻录任务Saga流程说明",
//            "data", flowInfo
//        );
//    }
//
//    /**
//     * 模拟批量测试
//     */
//    @PostMapping("/burn/batch")
//    public Map<String, Object> batchTest(@RequestParam(defaultValue = "3") int count) {
//        try {
//            log.info("🚀 开始批量Saga测试，数量: {}", count);
//
//            for (int i = 1; i <= count; i++) {
//                Long discId = 1000L + i;
//                Long driveId = 2000L + i;
//
//                burnTaskSaga.start(discId, driveId);
//                log.info("启动第{}个Saga: discId={}, driveId={}", i, discId, driveId);
//
//                // 间隔一点时间避免并发问题
//                Thread.sleep(100);
//            }
//
//            return Map.of(
//                "ok", true,
//                "msg", String.format("✅ 成功启动 %d 个刻录Saga，请查看控制台日志", count),
//                "data", Map.of(
//                    "count", count,
//                    "说明", "每个Saga都会独立执行完整的三步流程"
//                )
//            );
//
//        } catch (Exception e) {
//            log.error("批量测试失败", e);
//            return Map.of(
//                "ok", false,
//                "msg", "批量测试失败: " + e.getMessage()
//            );
//        }
//    }
//}