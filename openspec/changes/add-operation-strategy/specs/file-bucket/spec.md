# Spec Delta

## Purpose

定义文件桶：外部 S3 / JuiceFS 桶在系统中的身份，以及桶名唯一、不可修改、不可删除的约束。

## ADDED Requirements

### Requirement: 文件桶身份
系统 SHALL 用独立的 `Bucket` 聚合表示外部文件桶，字段只包括 `bucketId` 和 `bucketName`。

#### Scenario: 创建文件桶
- **WHEN** 操作人员提交一个非空桶名
- **THEN** 系统创建文件桶并返回 `bucketId`

#### Scenario: 缺少桶名
- **WHEN** 创建文件桶时桶名为空
- **THEN** 系统拒绝创建并返回明确错误

### Requirement: 桶名全局唯一
`bucketName` MUST 全局唯一，系统在创建时校验重复。

#### Scenario: 重复桶名
- **WHEN** 使用已存在的桶名创建文件桶
- **THEN** 系统拒绝创建并返回“桶名已存在”

#### Scenario: 并发创建同名桶
- **WHEN** 两个请求同时创建同一桶名
- **THEN** 数据库唯一索引保证只有一个成功，另一个返回明确错误

### Requirement: 桶名格式

`bucketName` MUST 是值对象 `BucketName`，并满足 S3 / JuiceFS 桶名格式约束。

#### Scenario: 合法桶名
- **WHEN** 提交 `my-bucket-01` 或 `data.archive.2026`
- **THEN** 系统接受该桶名

#### Scenario: 长度非法
- **WHEN** 桶名少于 3 个字符或多于 63 个字符
- **THEN** 系统拒绝创建并返回明确错误

#### Scenario: 字符非法
- **WHEN** 桶名包含大写字母、下划线或其他不允许的字符
- **THEN** 系统拒绝创建并返回明确错误

#### Scenario: 开头或结尾非法
- **WHEN** 桶名以 `-` 或 `.` 开头或结尾
- **THEN** 系统拒绝创建并返回明确错误

#### Scenario: 连续点或相邻符号非法
- **WHEN** 桶名包含 `..`、`-.` 或 `.-`
- **THEN** 系统拒绝创建并返回明确错误

#### Scenario: IP 地址形式
- **WHEN** 桶名是 `192.168.1.1` 这类 IP 地址形式
- **THEN** 系统拒绝创建并返回明确错误

### Requirement: 桶名不可修改
文件桶创建后，`bucketName` MUST NOT 被修改；系统不提供改名接口。

#### Scenario: 尝试修改桶名
- **WHEN** 调用方请求修改桶名
- **THEN** 系统没有对应入口，桶名保持不变

### Requirement: 桶不允许删除
文件桶 MUST NOT 被删除，系统不提供删除接口。

#### Scenario: 尝试删除桶
- **WHEN** 调用方请求删除文件桶
- **THEN** 系统没有对应入口，桶保持存在

### Requirement: 桶可以先于策略存在
系统 SHALL 允许创建尚未绑定策略的文件桶；此时文件入盘被拒绝，直到配置策略。

#### Scenario: 空桶接收文件
- **WHEN** 文件消息指向一个尚未绑定策略的桶
- **THEN** 系统拒绝入盘并提示“文件桶尚未配置策略”

### Requirement: 桶查询
系统 SHALL 提供文件桶列表和详情查询，并返回桶绑定的策略 ID（未绑定时为空）。

#### Scenario: 查询桶详情
- **WHEN** 调用方按 `bucketId` 查询文件桶
- **THEN** 系统返回 `bucketId`、`bucketName` 和当前绑定的 `strategyId`
