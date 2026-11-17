/**
 * 领域层输出端口（Repository）。
 *
 * <p>本包定义领域层对持久化和外部技术能力的抽象，由
 * {@code device-job-infrastructure} 模块的 {@code org.dxy.infrastructure.adapter}
 * 包提供实现。领域模型只依赖本包接口，不依赖数据库框架、Spring 或厂商 SDK。</p>
 *
 * <h2>命名规范</h2>
 * <ul>
 *   <li>聚合及领域数据端口统一使用 {@code Repository} 后缀，例如
 *       {@code TaskRepository}、{@code LogicalDiscRepository}。</li>
 *   <li>实现类放在 {@code infrastructure.adapter} 包，统一命名为
 *       {@code XxxRepositoryImpl}。</li>
 *   <li>{@code IdGenerator} 是分布式 ID 生成技术端口；除这类明确的技术能力外，
 *       新增持久化端口不得使用 {@code Store}、{@code Port}、{@code Dao} 或
 *       {@code Service} 后缀。</li>
 *   <li>端口名称按业务用途命名，不按 MySQL、Redis、MinIO 等技术实现命名。</li>
 * </ul>
 *
 * <h2>方法命名规范</h2>
 * <ul>
 *   <li>聚合仓储统一继承 {@link org.dxy.domain.port.repository.BaseRepository}，复用
 *       {@code save}、{@code saveBatch}、{@code update}、{@code updateBatch}、
 *       {@code getById}、{@code listByIds}、{@code list}、{@code count}、
 *       {@code existsById}、{@code removeById}、{@code removeByIds} 等实体级能力。</li>
 *   <li>{@code save(entity)}：新增或保存聚合状态；批量保存使用
 *       {@code saveBatch(entities)}。写操作成功返回 {@code true}，未完成时返回
 *       {@code false}。</li>
 *   <li>包含关联资源初始化、分配结果落库等专项语义的方法不得重载 {@code save}；
 *       必须使用明确的领域动词，例如 {@code provision}、{@code saveAllocation}、
 *       {@code saveWithBindings}。</li>
 *   <li>包含级联清理或生命周期动作的方法不得重载 {@code removeById/removeByIds}；
 *       必须使用明确的领域动词，例如 {@code decommission/decommissionBatch}、
 *       {@code purge/purgeBatch} 或 {@code removeWithBindings}。</li>
 *   <li>{@code update(entity)}：更新既有聚合；批量更新使用
 *       {@code updateBatch(entities)}。批量写操作仅在全部元素处理成功时返回
 *       {@code true}。</li>
 *   <li>{@code removeById(id)}：按标识删除；批量删除统一使用
 *       {@code removeByIds(ids)}；目标不存在或未实际删除时返回 {@code false}。</li>
 *   <li>{@code getById(id)}：按标识查询单个对象，不存在时返回 {@code null}；
 *       {@code listByIds(ids)} 的结果不包含不存在的对象。</li>
 *   <li>{@code list()}：查询全部；条件列表查询使用 {@code listByXxx(...)}。</li>
 *   <li>{@code getOneByXxx(...)}：按业务条件取一条；是否允许不存在及其返回形式由具体
 *       仓储契约决定。</li>
 *   <li>{@code countByXxx(...)}、{@code existsByXxx(...)}：统计和存在性判断；
 *       存在性方法统一使用 {@code exists}，不得使用 {@code exist}。</li>
 * </ul>
 *
 * <p>基础仓储提供完整实体级 CRUD 契约；具体聚合不允许某项操作时，实现必须抛出明确的
 * 业务异常，不能静默跳过。仓储查询不使用 {@code findById}、{@code findAll}、
 * {@code load}、{@code delete} 等历史名称。</p>
 *
 * <p>基础仓储只定义方法签名，不提供默认实现、参数校验或遍历逻辑；所有执行逻辑由
 * 基础设施仓储实现承担。</p>
 *
 * <h2>端口纯净性</h2>
 * <ul>
 *   <li>方法签名只能使用领域聚合、实体、值对象及 JDK 类型。</li>
 *   <li>禁止出现任何数据库框架、缓存客户端、消息客户端或厂商 SDK 类型。</li>
 *   <li>查询条件应表达为普通参数或领域值对象，SQL、锁语法和技术查询对象全部收敛在
 *       基础设施适配器中。</li>
 *   <li>端口不承载领域规则；聚合规则留在聚合，跨聚合规则留在领域服务，事务和编排留在
 *       {@code device-job-case}。</li>
 *   <li>端口不得直接发布领域事件；应用层在事务提交后统一发布聚合
 *       {@code pullEvents()} 返回的事件。</li>
 * </ul>
 */
package org.dxy.domain.port.repository;
