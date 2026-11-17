/**
 * 基础设施适配器。
 *
 * <p>实现 case 和 domain 定义的输出端口，负责数据库、硬件和对象存储等技术能力，
 * 不承载领域规则或业务编排。</p>
 *
 * <p>命名约定：</p>
 * <ul>
 *   <li>{@code XxxRepository} 端口实现统一命名为 {@code XxxRepositoryImpl}。</li>
 *   <li>其他存量技术端口实现以 {@code Impl} 结尾；新增持久化端口应优先遵循
 *       {@code Repository/RepositoryImpl} 规范。</li>
 *   <li>数据库查询条件、框架查询对象、事务锁和持久化对象转换收敛在本层，
 *       不得泄漏到 domain 或 case。</li>
 *   <li>适配器只负责技术访问和类型转换，不决定领域状态、业务策略或跨聚合流程。</li>
 * </ul>
 */
package org.dxy.infrastructure.adapter;
