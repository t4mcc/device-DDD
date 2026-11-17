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
 *   <li>MyBatis-Plus 查询与更新必须使用 Lambda Wrapper 和 PO getter 引用，
 *       不得硬编码数据库列名。</li>
 *   <li>状态、类型等已有枚举定义的持久化值必须使用枚举 {@code name()}，
 *       不得重复硬编码字符串。</li>
 *   <li>仓储适配器只能依赖 {@code dao.service}，不得直接注入或调用 Mapper；
 *       Mapper 仅由 Service 实现承接。</li>
 *   <li>通用 CRUD 通过 {@code AbstractRepository} 委托给 MyBatis-Plus Service，
 *       批量方法必须调用框架批处理能力，不得循环调用单条仓储方法。</li>
 *   <li>具体仓储不得重复覆盖无额外语义的通用 CRUD；排序、筛选或关联加载必须通过
 *       明确命名的专项查询表达，不得隐藏在通用 {@code list/getById} 中。</li>
 *   <li>适配器只负责技术访问和类型转换，不决定领域状态、业务策略或跨聚合流程。</li>
 *   <li>聚合和实体 ID 必须由上层生成并通过 Converter 显式映射；适配器、DAO Service
 *       和 MyBatis-Plus 不负责补装或生成业务 ID。</li>
 *   <li>审计字段统一由 MyBatis-Plus 自动填充，适配器不得手工设置或复制
 *       {@code createTime}/{@code updateTime} 等字段。</li>
 * </ul>
 */
package org.dxy.infrastructure.adapter;
