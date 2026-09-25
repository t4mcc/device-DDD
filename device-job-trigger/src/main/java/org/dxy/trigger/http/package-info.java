/**
 * HTTP 接口层（Trigger）。
 *
 * <h3>接口约定（强制）</h3>
 * <ul>
 *   <li>所有 Controller 统一使用 {@code @RequestBody} 接收请求，
 *       <b>不使用</b> {@code @PathVariable} / {@code @RequestParam}；
 *       资源 ID（deviceId / driveId / magazineId / robotId / taskId 等）一律放在请求体中。</li>
 *   <li>请求 DTO 统一定义在 {@code device-job-type} 模块的 {@code org.dxy.type.dto.*} 包，
 *       Controller 只引用，不在本层定义内嵌 record。</li>
 *   <li>Controller 只做「DTO → 命令」的转换与异常包装，业务逻辑放在 case 层用例。</li>
 * </ul>
 *
 * <p>示例：{@code POST /api/devices/drum/rotate}，body {@code RotateDrumRequest(deviceId, column)}。</p>
 */
package org.dxy.trigger.http;
