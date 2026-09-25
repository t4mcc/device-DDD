/**
 * 数据传输对象（DTO）集中定义包。
 *
 * <h3>约定</h3>
 * <ul>
 *   <li>HTTP 请求 / 响应 DTO 统一定义在本模块（{@code device-job-type}），
 *       供 {@code device-job-trigger} 等上层引用，避免在 Controller 内嵌定义。</li>
 *   <li>子包按领域划分：{@code dto.device}（设备控制类请求）、
 *       {@code dto.task}（任务类请求）等。</li>
 *   <li>请求对象优先使用 {@code record}（Jackson 原生支持），字段与接口入参一一对应。</li>
 * </ul>
 */
package org.dxy.type.dto;
