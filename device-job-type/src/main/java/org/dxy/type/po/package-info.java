/**
 * MyBatis-Plus 持久化对象（PO）。
 *
 * <p>本包只描述数据库表结构及其持久化映射，不承载领域规则、业务编排或跨聚合逻辑。
 * PO 与领域对象之间的转换由基础设施层 Converter 或 Repository Adapter 完成。</p>
 *
 * <h2>基础字段</h2>
 * <ul>
 *   <li>所有 PO 必须继承 {@link org.dxy.type.po.BasePO}。</li>
 *   <li>{@code createBy}、{@code createTime}、{@code updateBy}、
 *       {@code updateTime} 和 {@code delFlag} 统一由 {@code BasePO} 声明，
 *       子类不得重复声明或使用其他名称表达相同含义。</li>
 *   <li>审计字段由 MyBatis-Plus {@code MetaObjectHandler} 自动填充；新增 PO 对应的
 *       数据库表必须包含 {@code create_by}、{@code create_time}、{@code update_by}、
 *       {@code update_time} 和 {@code del_flag} 列。</li>
 *   <li>Converter、Repository Adapter 和 DAO Service 不得调用当前时间或读取旧记录来
 *       手工设置、复制审计字段。</li>
 *   <li>{@code delFlag} 使用字符串值：{@code 0} 表示正常，{@code 1} 表示已删除；
 *       常规删除必须使用 MyBatis-Plus 逻辑删除能力。</li>
 * </ul>
 *
 * <h2>主键规则</h2>
 * <ul>
 *   <li>{@code id} 不放入 {@code BasePO}。不同表可能使用 {@code id}、
 *       {@code processId} 或复合业务键，主键字段由具体 PO 声明。</li>
 *   <li>具有单个 {@link java.lang.Long} 主键的 PO，统一使用
 *       {@code @TableId(type = IdType.ASSIGN_ID)}，不得改用数据库自增或
 *       {@code IdType.INPUT}。</li>
 *   <li>聚合和实体 ID 必须由应用层或领域层在创建对象时生成；Converter 必须把该 ID
 *       显式映射到 PO 主键。基础设施层不得生成、替换或通过查询旧记录补装 ID。</li>
 *   <li>使用复合业务键的关系 PO 不虚构 {@code id} 字段，也不声明错误的单字段
 *       {@code @TableId}；其唯一性由数据库主键或唯一索引保证。</li>
 * </ul>
 *
 * <h2>关系表与逻辑删除</h2>
 * <ul>
 *   <li>逻辑删除后重新插入相同复合业务键可能触发主键冲突。需要执行“关系替换”的表，
 *       应由 DAO Service 提供明确的物理删除方法。</li>
 *   <li>Repository Adapter 只能调用 DAO Service，不得为了物理删除直接依赖 Mapper。</li>
 *   <li>物理删除仅用于复合键关系替换等明确场景，普通聚合表仍遵循统一逻辑删除规则。</li>
 * </ul>
 *
 * <h2>变更要求</h2>
 * <ul>
 *   <li>新增或修改 PO 字段时，必须同步新增 Flyway 迁移，不得修改已经执行的历史迁移。</li>
 *   <li>PO 使用 Lombok 简化访问器和构造代码；继承字段由 MyBatis-Plus 自动填充，
 *       不要求通过子类 {@code @Builder} 手工赋值。</li>
 *   <li>PO 不引用领域聚合、Repository、Spring Bean 或基础设施实现类型。</li>
 * </ul>
 */
package org.dxy.type.po;
