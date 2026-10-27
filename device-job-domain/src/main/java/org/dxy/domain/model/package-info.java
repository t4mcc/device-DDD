/**
 * 领域模型顶层。
 *
 * <p>聚合根及聚合内部子实体放在 {@code aggregate} 子包；不属于单一聚合根的
 * 跨聚合创建产物（如 {@code DeviceComposition}）与其领域工厂同放在本包，
 * 保持“工厂和产物同包”。</p>
 *
 * <p>当跨聚合复合工厂达到三个以上时，再考虑拆分独立的 {@code domain.factory} 包。</p>
 */
package org.dxy.domain.model;
