package org.dxy.cases.support;

import org.dxy.domain.model.vo.DeviceResult;

/**
 * 硬件动作结果校验。
 * <p>手动控制类用例同步调用硬件后把结果转成对外的 {@link DeviceResult}：
 * 失败时带上动作名与错误码/消息，供 Trigger 层转成失败响应。</p>
 */
public final class HardwareResults {

    private HardwareResults() {
    }

    /**
     * 校验硬件结果并转换为对外结果（成功 → ok；失败 → 带动作名的失败结果）。
     *
     * @param result 硬件返回（null 视为失败）
     * @param action 动作名（用于错误信息，如"弹出抽片"）
     */
    public static DeviceResult ensure(DeviceResult result, String action) {
        if (result != null && result.isSuccess()) {
            return DeviceResult.ok();
        }
        String code = result != null && result.getErrorCode() != null && !result.getErrorCode().isBlank()
                ? result.getErrorCode()
                : "HARDWARE_FAILED";
        return DeviceResult.fail(code, action + "失败：" + describe(result));
    }

    /** 资源不存在等前置校验失败 */
    public static DeviceResult notFound(String message) {
        return DeviceResult.fail("NOT_FOUND", message);
    }

    /** 流程动作必须成功的硬件调用：失败时抛出，交给流程终态收敛。 */
    public static void requireSuccess(DeviceResult result, String action) {
        DeviceResult checked = ensure(result, action);
        if (!checked.isSuccess()) {
            throw new IllegalStateException(checked.getMessage());
        }
    }

    private static String describe(DeviceResult result) {
        if (result == null) {
            return "硬件无返回";
        }
        StringBuilder sb = new StringBuilder();
        if (result.getMessage() != null && !result.getMessage().isBlank()) {
            sb.append(result.getMessage());
        }
        return sb.length() > 0 ? sb.toString() : "硬件返回失败";
    }
}
