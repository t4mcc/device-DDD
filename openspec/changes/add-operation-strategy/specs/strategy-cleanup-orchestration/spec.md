# Spec Delta

## Purpose

定义策略驱动的文件清理：手动、刻录后、定时三种模式，以及将清理请求异步发送给上层文件系统而不占用设备串行执行队列。

## ADDED Requirements

### Requirement: 手动清理模式
当清理策略为 `MANUAL` 时，系统 MUST NOT 在刻录完成或定时巡检时自动发起清理。

#### Scenario: 刻录完成不自动清理
- **WHEN** BURN 成功且策略为 `MANUAL`
- **THEN** 系统不发起该逻辑盘文件的自动清理

#### Scenario: 人工发起清理
- **WHEN** 操作人员显式发起文件清理
- **THEN** 系统仍可发起清理请求

### Requirement: 刻录完成清理模式
当清理策略为 `AFTER_BURN` 时，系统 SHALL 在 BURN 成功且文件归档状态更新完成后，为该逻辑盘的文件发起异步清理请求。

#### Scenario: 归档后触发清理
- **WHEN** BURN 成功且相关文件已完成 `archived` 状态更新
- **THEN** 系统向上层文件系统发起异步清理请求

#### Scenario: 归档状态尚未完成
- **WHEN** BURN 成功但文件归档状态尚未完成更新
- **THEN** 系统不得提前发起清理请求

### Requirement: 定时清理模式
当清理策略为 `SCHEDULED` 时，系统 SHALL 在 cron 到期时扫描该策略下已归档且仍存在在线副本的文件并发起清理请求。

#### Scenario: cron 到期扫描
- **WHEN** 清理 cron 到期且存在已归档但 `online` 仍为真的文件
- **THEN** 系统发起异步清理请求

#### Scenario: 没有可清理文件
- **WHEN** 清理 cron 到期但没有已归档在线文件
- **THEN** 系统不发起请求

### Requirement: 清理与设备任务解耦
策略触发的自动清理 SHALL 作为异步文件系统请求执行，MUST NOT 为自动清理创建占用设备串行队列的 CLEAN 任务，也不得阻塞同一设备的 BURN 或 MIGRATE 任务。

#### Scenario: 清理不占用设备
- **WHEN** 自动清理请求正在执行
- **THEN** 同一设备仍可继续调度 BURN 或 MIGRATE 任务

#### Scenario: 手动清理入口
- **WHEN** 操作人员使用现有手动清理入口
- **THEN** 系统仍按现有手动清理契约执行

### Requirement: 清理请求幂等
同一批文件的清理请求 MUST 具备幂等性，重复的刻录完成事件或定时巡检不得重复删除或重复提交同一文件。

#### Scenario: 重复请求
- **WHEN** 同一文件已成功提交清理后再次触发清理
- **THEN** 系统跳过已清理文件，不重复提交

### Requirement: 清理失败不改变归档状态
清理请求失败 MUST NOT 将文件标记为在线副本已删除，文件应保持可重试状态。

#### Scenario: 异步清理失败
- **WHEN** 上层文件系统返回清理失败
- **THEN** 文件仍保持 `archived` 状态，在线副本标记不被错误移除

### Requirement: 清理与回迁互不阻塞
清理请求 SHALL NOT 等待回迁完成；回迁也 MUST NOT 依赖清理是否完成。

#### Scenario: 清理与回迁并行
- **WHEN** 同一逻辑盘同时满足清理和回迁条件
- **THEN** 系统可以分别发起清理请求和回迁任务，二者互不阻塞
