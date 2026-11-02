/**
 * 基础设施适配器。
 *
 * <p>实现 biz 的端口与 domain 的 repository 端口，负责数据库、Redis、硬件、
 * 对象存储、SSH 等技术能力，不承载领域规则或业务编排。</p>
 *
 * <p>命名约定：</p>
 * <ul>
 *   <li>所有实现类统一以 {@code Impl} 结尾，例如 {@code DeviceExecutionImpl}、
 *       {@code DeviceProvisionStoreImpl}。</li>
 *   <li>数据库实体 CRUD 端口实现使用 {@code XxxRepositoryImpl}，继承
 *       {@code AbstractMPJRepository}，只实现 {@code mpjService()}。</li>
 *   <li>数据库访问统一经 {@code infrastructure.dao.service} 的 MPJ Service，
 *       {@code RepositoryImpl} 不直接注入 Mapper。</li>
 *   <li>端口配套值类型使用 {@code domain.value} 的不可变 record；适配器只做
 *       类型转换、重试、连接与协议处理。</li>
 * </ul>
 */
package org.dxy.infrastructure.adapter;
