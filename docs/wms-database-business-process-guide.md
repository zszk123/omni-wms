# WMS 数据库表 → 业务流程 → 接口 全链路说明

> 适用范围：`sql/wms.sql` 中全部 24 张 WMS 表。按建表顺序逐表说明：该表承载的业务流程、对应接口（无接口写 Service，无 Service 写 Mapper），每个接口单独成节，写明 HTTP 方法、完整路径、权限标识、建议角色、处理流程，以及按执行先后顺序排列的异常。
>
> 代码位置：分支 `feature/wms-inbound-outbound-stock`（工作区 `Wms-worktrees/wms-inbound-outbound-stock`），模块 `ruoyi-wms`。

---

## 0. 阅读约定

### 0.1 统一返回体

所有接口遵循 RuoYi 前后端分离规范，跨域由 `ResourcesConfig` / `CorsFilter` 全局放行，返回体统一：

- 列表查询返回 `TableDataInfo`：`{ code, msg, total, rows[] }`
- 其余返回 `AjaxResult`：`{ code, msg, data }`
- 业务校验失败（`ServiceException`）：HTTP 200，`code = 500`，`msg` 为下文列出的异常文案
- 参数校验失败（`@Validated`）：HTTP 200，`code = 500`，`msg` 为校验注解默认提示
- 无接口权限：HTTP 200，`code = 403`
- 未登录：HTTP 200，`code = 401`

### 0.2 路径前缀

下文路径均为 Controller 映射的完整路径（如 `/wms/warehouse/list`）。服务默认无 `context-path`，若经网关代理需自行拼接网关前缀。

### 0.3 状态与流水类型速查

单据状态值来自建表注释，流程图中以文字标注：

| 单据 | 状态流转 |
|---|---|
| 预约单 asn | 1 待收货 → 2 已收货 / 3 已取消 |
| 收货单 receive | 1 待质检 → 2 已质检 → 3 已完成 |
| 上架任务 putaway_task | 1 待上架 → 2 上架中 → 3 已上架 |
| 退货单 return_in | 1 待验货 → 2 已验货 → 3 已完成 |
| 出库单 out_order | 1 待分配 → 2 已分配 → 3 拣货中 → 4 待复核 → 5 已复核 → 6 已发货；任一未发货状态可 → 7 已取消 |
| 波次 wave | 1 待拣货 → 2 拣货中 → 3 已完成 |
| 拣货任务 pick_task | 1 待拣 → 2 拣货中 → 3 已完成 / 4 已取消 |
| 复核任务 check_task | 1 待复核 → 2 已复核 / 3 异常 |
| 库存 stock.stock_status | 1 正常 / 2 冻结 |
| 盘点计划 inventory_plan | 1 待开始 → 2 盘点中 → 3 已完成 / 4 已取消 |
| 盘点明细 inventory_detail | 1 待盘 → 2 已盘 → 3 已调整库存 |

库存流水 `stock_log.change_type`：1 上架入库、2 发货出库、3 移库转出、4 移库转入、5 盘盈、6 盘亏。

---

## 1. 权限体系：做哪几层，各由谁负责

### 1.1 接口权限（已实现，必须做）

每个接口通过 `@PreAuthorize("@ss.hasPermi('wms:模块:动作')")` 校验。权限串登记在 `sys_menu`（菜单类型为"按钮"，写入 `perms` 字段），通过 `sys_role_menu` 授予角色；用户登录后 RuoYi 把其全部角色的权限串汇总进 `LoginUser.permissions`，`@ss.hasPermi` 据此判断。下文每个接口给出的"权限标识"就是需要登记到 `sys_menu.perms` 的字符串，"建议角色"就是应勾选该按钮的角色。

约定动作命名：`list` 列表、`query` 详情、`add` 新增、`edit` 修改/状态推进、`remove` 删除；盘点模块额外拆出 `execute`（盘点执行）与 `adjust`（差异调整），实现"盘点的人不能改库存"。

### 1.2 数据权限（当前未做，按需补）

RuoYi 自带 `@DataScope` 只做部门级过滤，WMS 没有仓库级隔离：拥有 `wms:stock:list` 的用户能看到所有仓库的库存。若业务要求"某角色只能看自己仓库"，有两种落地方式，二选一：

1. 在 `sys_user` 扩展 `warehouse_ids`，在 Service 查询层按当前用户仓库过滤（轻量，推荐）；
2. 自定义 `@WarehouseScope` 注解 + AOP，仿照 `@DataScope` 拼接 SQL（重，但与 RuoYi 风格一致）。

### 1.3 操作级权限（部分实现，靠业务校验）

部分"谁能做"的规则不依赖权限串，而在 Service 内校验：拣货任务只能由开始拣货的人完成；上架任务只能由领取人完成；盘点差异调整需同时持有 `wms:inventory:adjust`。这类规则属于业务约束，不能替代接口权限。

### 1.4 数据库权限（独立，归 DBA）

应用连接 MySQL 的账号权限由 DBA 管理：生产环境只授予所连库的 `SELECT/INSERT/UPDATE/DELETE`，不授 `DROP/ALTER`；应用代码无法也不应控制这一层。表结构变更走 `sql/` 脚本由 DBA 执行。

### 1.5 结论

接口权限是底线，已在全部 79 个接口落地；数据库权限与接口权限互不替代，由 DBA 独立配置；仓库级数据权限当前为空，建议在上线前按 1.2 补齐。

### 1.6 建议角色清单

| 角色 | 职责 |
|---|---|
| 仓库管理员 | 维护仓库、库区、库位、SKU、供应商 |
| 采购员 | 创建到货预约单 |
| 收货员 | 收货登记 |
| 质检员 | 质检判定 |
| 上架员 | 领取并完成上架 |
| 退货处理员 | 退货单创建与验货 |
| 出库专员 | 出库单创建、分配、取消 |
| 波次调度员 | 生成波次 |
| 拣货员 | 拣货任务开始、完成 |
| 复核员 | 复核提交 |
| 发运员 | 发运登记 |
| 库存管理员 | 库存/流水查询、快照生成、移库 |
| 盘点主管 | 盘点计划创建/开始/完成/取消、差异调整 |
| 盘点员 | 明细盘点提交 |
| 系统管理员 | 分配以上角色与菜单按钮 |

---

## 2. 整体业务地图

```mermaid
flowchart LR
    subgraph G1[基础资料]
        A1[wms_warehouse 仓库]
        A2[wms_zone 库区]
        A3[wms_location 库位]
        A4[wms_item SKU]
        A5[wms_supplier 供应商]
    end
    subgraph G2[采购入库]
        B1[wms_asn / asn_detail]
        B2[wms_receive / receive_detail]
        B3[wms_qc_record]
        B4[wms_putaway_task]
    end
    subgraph G3[退货入库]
        C1[wms_return_in]
        C2[wms_putaway_task]
    end
    subgraph G4[出库]
        D1[wms_out_order / out_order_detail]
        D2[wms_wave]
        D3[wms_pick_task]
        D4[wms_check_task]
        D5[wms_ship]
    end
    subgraph G5[库存域]
        E1[wms_stock]
        E2[wms_stock_log]
        E3[wms_stock_snapshot]
        E4[wms_stock_move]
        E5[wms_inventory_plan / inventory_detail]
    end
    A1 & A2 & A3 & A4 & A5 -.校验.-> B1
    B1 --> B2 --> B3 --> B4
    C1 --> C2
    B4 & C2 -- "qty +n，流水类型1" --> E1
    B4 & C2 --> E2
    D1 --> D2 --> D3 --> D4 --> D5
    D1 -- "locked_qty +n" --> E1
    D5 -- "qty/locked_qty -n，流水类型2" --> E1
    D5 --> E2
    E3 -- "当天快照 INSERT...SELECT" --> E1
    E4 -- "源-目标+，流水类型3/4" --> E1
    E4 --> E2
    E5 -- "差异调整，流水类型5/6" --> E1
    E5 --> E2
```

说明：五个基础资料表是全部单据的校验来源；采购入库与退货入库是库存的唯一入口（流水类型 1）；出库链路先锁定再扣减（流水类型 2）；库存域的快照只读、移库与盘点只改既有库存的分布或数量，不产生新的入库来源。

---

## 3. 基础资料（1.1 ~ 1.5）

### 3.1 wms_warehouse 仓库

**业务流程**：仓库管理员维护仓库主数据（编码、名称、地址、状态），供库区、库位以及所有入出库单据引用。删除前校验其下无库区。

#### 3.1.1 仓库列表

- HTTP 方法：GET
- 完整路径：`/wms/warehouse/list`
- 权限标识：`wms:warehouse:list`
- 建议角色：仓库管理员、库存管理员、出库专员、盘点主管
- 处理流程：
  1. 接收查询参数（仓库名称模糊、状态等）并调用 `startPage()` 启动 PageHelper 分页；
  2. 调用 `IWmsWarehouseService.selectWarehouseList(query)`，内部委托 `WmsWarehouseMapper.selectWarehouseList`；
  3. 以 `TableDataInfo` 返回 `total` 与 `rows`。
- 按序异常：无业务异常；分页参数非法时由 PageHelper 忽略并退化为全量查询。

#### 3.1.2 仓库树

- HTTP 方法：GET
- 完整路径：`/wms/warehouse/tree`
- 权限标识：`wms:warehouse:list`
- 建议角色：仓库管理员、库存管理员、出库专员、盘点主管
- 处理流程：
  1. 查询全部启用仓库；
  2. 调用 `IWmsWarehouseService.buildWarehouseTree(warehouses)` 组装"仓库 → 库区 → 库位"三级树；
  3. 以 `AjaxResult.success(tree)` 返回。
- 按序异常：无业务异常。

#### 3.1.3 仓库详情

- HTTP 方法：GET
- 完整路径：`/wms/warehouse/{id}`
- 权限标识：`wms:warehouse:query`
- 建议角色：仓库管理员
- 处理流程：
  1. 从路径取 `id`；
  2. 调用 `IWmsWarehouseService.selectWarehouseById(id)` → `WmsWarehouseMapper.selectWarehouseById`；
  3. 以 `AjaxResult.success(warehouse)` 返回，不存在时 `data` 为 `null`。
- 按序异常：无业务异常。

#### 3.1.4 新增仓库

- HTTP 方法：POST
- 完整路径：`/wms/warehouse`
- 权限标识：`wms:warehouse:add`
- 建议角色：仓库管理员
- 请求体：`WmsWarehouse`（`@Validated`，编码、名称等必填）
- 处理流程：
  1. 参数校验；
  2. 调用 `IWmsWarehouseService.insertWarehouse(warehouse)`：校验仓库编码唯一（`checkWarehouseCodeUnique`）→ 设置创建人/创建时间 → `WmsWarehouseMapper.insertWarehouse`；
  3. 返回 `AjaxResult.success()`（仅新增时含受影响行数）。
- 按序异常：
  1. 参数校验失败（`@Validated` 默认提示）；
  2. `仓库编码已存在，请重新输入`。

#### 3.1.5 修改仓库

- HTTP 方法：PUT
- 完整路径：`/wms/warehouse`
- 权限标识：`wms:warehouse:edit`
- 建议角色：仓库管理员
- 请求体：`WmsWarehouse`（`@Validated`，`id` 必填）
- 处理流程：
  1. 参数校验；
  2. 调用 `IWmsWarehouseService.updateWarehouse(warehouse)`：校验编码唯一（排除自身）→ 设置更新人/更新时间 → `WmsWarehouseMapper.updateWarehouse`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库编码已存在，请重新输入`。

#### 3.1.6 删除仓库

- HTTP 方法：DELETE
- 完整路径：`/wms/warehouse/{ids}`
- 权限标识：`wms:warehouse:remove`
- 建议角色：仓库管理员
- 路径参数：`ids`，多个以逗号分隔
- 处理流程：
  1. 拆分 `ids`；
  2. 逐个调用 `IWmsWarehouseService.deleteWarehouseById(id)`：校验该仓库下无库区（`WmsZoneMapper.countByWarehouseId`）→ `WmsWarehouseMapper.deleteWarehouseById`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `仓库下存在库区，不能删除`；
  2. 若仍被库位/单据引用，由数据库外键约束抛出 `DataIntegrityViolationException`，经全局异常处理器转为通用错误。

### 3.2 wms_zone 库区

**业务流程**：仓库管理员在仓库下划分库区（存储/拣选/暂存/退货），库位必须归属某个库区。删除前校验其下无库位。

#### 3.2.1 库区列表

- HTTP 方法：GET
- 完整路径：`/wms/zone/list`
- 权限标识：`wms:zone:list`
- 建议角色：仓库管理员、库存管理员
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsZoneService.selectZoneList(query)` → `WmsZoneMapper.selectZoneList`；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 3.2.2 库区详情

- HTTP 方法：GET
- 完整路径：`/wms/zone/{id}`
- 权限标识：`wms:zone:query`
- 建议角色：仓库管理员
- 处理流程：
  1. 调用 `IWmsZoneService.selectZoneById(id)` → `WmsZoneMapper.selectZoneById`；
  2. 返回 `AjaxResult.success(zone)`。
- 按序异常：无业务异常。

#### 3.2.3 新增库区

- HTTP 方法：POST
- 完整路径：`/wms/zone`
- 权限标识：`wms:zone:add`
- 建议角色：仓库管理员
- 请求体：`WmsZone`（`@Validated`，仓库 ID、库区编码、名称必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsZoneService.insertZone(zone)`：校验所属仓库存在（`WmsWarehouseMapper.selectWarehouseById`）→ 校验库区编码唯一 → 填充创建信息 → `WmsZoneMapper.insertZone`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `所属仓库不存在`；
  3. `库区编码已存在，请重新输入`。

#### 3.2.4 修改库区

- HTTP 方法：PUT
- 完整路径：`/wms/zone`
- 权限标识：`wms:zone:edit`
- 建议角色：仓库管理员
- 请求体：`WmsZone`（`@Validated`，`id` 必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsZoneService.updateZone(zone)`：校验所属仓库存在 → 校验库区编码唯一（排除自身）→ 填充更新信息 → `WmsZoneMapper.updateZone`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `所属仓库不存在`；
  3. `库区编码已存在，请重新输入`。

#### 3.2.5 删除库区

- HTTP 方法：DELETE
- 完整路径：`/wms/zone/{ids}`
- 权限标识：`wms:zone:remove`
- 建议角色：仓库管理员
- 路径参数：`ids`，多个以逗号分隔
- 处理流程：
  1. 拆分 `ids`；
  2. 逐个 `IWmsZoneService.deleteZoneById(id)`：校验库区下无库位（`WmsLocationMapper.countByZoneId`）→ `WmsZoneMapper.deleteZoneById`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `库区下存在库位，不能删除`；
  2. 被引用时由数据库外键约束拦截。

### 3.3 wms_location 库位

**业务流程**：仓库管理员在库区下建库位（编码末段第 1 位为层，后 2 位为序号），可单独启用/停用。入库上架、移库、盘点开始都要求库位启用。

#### 3.3.1 库位列表

- HTTP 方法：GET
- 完整路径：`/wms/location/list`
- 权限标识：`wms:location:list`
- 建议角色：仓库管理员、库存管理员、上架员、盘点主管
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsLocationService.selectLocationList(location)` → `WmsLocationMapper.selectLocationList`；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 3.3.2 库位详情

- HTTP 方法：GET
- 完整路径：`/wms/location/{id}`
- 权限标识：`wms:location:query`
- 建议角色：仓库管理员
- 处理流程：
  1. `IWmsLocationService.selectLocationById(id)` → `WmsLocationMapper.selectLocationById`；
  2. 返回 `AjaxResult.success(location)`。
- 按序异常：无业务异常。

#### 3.3.3 新增库位

- HTTP 方法：POST
- 完整路径：`/wms/location`
- 权限标识：`wms:location:add`
- 建议角色：仓库管理员
- 请求体：`WmsLocation`（`@Validated`，仓库 ID、库区 ID、库位编码必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsLocationService.insertLocation(location)`：校验所属库区存在 → 校验库位所属仓库与库区一致 → 校验库位编码唯一 → 填充创建信息 → `WmsLocationMapper.insertLocation`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `所属库区不存在`；
  3. `库位所属仓库与库区不一致`；
  4. `库位编码已存在，请重新输入`。

#### 3.3.4 修改库位

- HTTP 方法：PUT
- 完整路径：`/wms/location`
- 权限标识：`wms:location:edit`
- 建议角色：仓库管理员
- 请求体：`WmsLocation`（`@Validated`，`id` 必填）
- 处理流程：同 3.3.3，校验编码唯一时排除自身，最后 `WmsLocationMapper.updateLocation`。
- 按序异常：
  1. 参数校验失败；
  2. `所属库区不存在`；
  3. `库位所属仓库与库区不一致`；
  4. `库位编码已存在，请重新输入`。

#### 3.3.5 启用/停用库位

- HTTP 方法：PUT
- 完整路径：`/wms/location/{id}/status/{status}`
- 权限标识：`wms:location:edit`
- 建议角色：仓库管理员
- 路径参数：`id` 库位 ID，`status` 目标状态（1 启用 / 0 停用）
- 处理流程：
  1. `IWmsLocationService.changeLocationStatus(id, status)`：校验 ID 非空 → 校验状态值只能是 0 或 1 → `WmsLocationMapper.updateLocationStatus`；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `库位ID不能为空`；
  2. `库位状态只能为0或1`。

#### 3.3.6 删除库位

- HTTP 方法：DELETE
- 完整路径：`/wms/location/{ids}`
- 权限标识：`wms:location:remove`
- 建议角色：仓库管理员
- 路径参数：`ids`，多个以逗号分隔
- 处理流程：
  1. 拆分 `ids`；
  2. 逐个 `IWmsLocationService.deleteLocationById(id)` → `WmsLocationMapper.deleteLocationById`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：无显式业务异常；若库位仍有库存或被任务引用，由数据库外键约束拦截（建议后续补"库位仍有库存不能删除"校验）。

### 3.4 wms_item SKU

**业务流程**：仓库管理员维护 SKU 主数据（编码格式"款号-颜色-尺码"、名称、规格、单位、状态）。所有单据明细校验 SKU 存在且启用。

#### 3.4.1 SKU 列表

- HTTP 方法：GET
- 完整路径：`/wms/item/list`
- 权限标识：`wms:item:list`
- 建议角色：仓库管理员、采购员、出库专员、库存管理员
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsItemService.selectItemList(item)` → `WmsItemMapper.selectItemList`；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 3.4.2 SKU 详情

- HTTP 方法：GET
- 完整路径：`/wms/item/{id}`
- 权限标识：`wms:item:query`
- 建议角色：仓库管理员
- 处理流程：
  1. `IWmsItemService.selectItemById(id)` → `WmsItemMapper.selectItemById`；
  2. 返回 `AjaxResult.success(item)`。
- 按序异常：无业务异常。

#### 3.4.3 新增 SKU

- HTTP 方法：POST
- 完整路径：`/wms/item`
- 权限标识：`wms:item:add`
- 建议角色：仓库管理员
- 请求体：`WmsItem`（`@Validated`）
- 处理流程：
  1. 参数校验；
  2. `IWmsItemService.insertItem(item)`：校验 SKU 编码唯一 → 填充创建信息 → `WmsItemMapper.insertItem`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `SKU编码已存在，请重新输入`。

#### 3.4.4 修改 SKU

- HTTP 方法：PUT
- 完整路径：`/wms/item`
- 权限标识：`wms:item:edit`
- 建议角色：仓库管理员
- 请求体：`WmsItem`（`@Validated`，`id` 必填）
- 处理流程：同 3.4.3，编码唯一校验排除自身，最后 `WmsItemMapper.updateItem`。
- 按序异常：
  1. 参数校验失败；
  2. `SKU编码已存在，请重新输入`。

#### 3.4.5 删除 SKU

- HTTP 方法：DELETE
- 完整路径：`/wms/item/{ids}`
- 权限标识：`wms:item:remove`
- 建议角色：仓库管理员
- 路径参数：`ids`，多个以逗号分隔
- 处理流程：
  1. 拆分 `ids`；
  2. 逐个 `IWmsItemService.deleteItemById(id)` → `WmsItemMapper.deleteItemById`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：无显式业务异常；被单据引用时由数据库外键约束拦截（建议改用停用而非删除）。

### 3.5 wms_supplier 供应商

**业务流程**：仓库管理员维护供应商主数据，到货预约单创建时校验供应商存在。

#### 3.5.1 供应商列表

- HTTP 方法：GET
- 完整路径：`/wms/supplier/list`
- 权限标识：`wms:supplier:list`
- 建议角色：仓库管理员、采购员
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsSupplierService.selectSupplierList(supplier)` → `WmsSupplierMapper.selectSupplierList`；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 3.5.2 供应商详情

- HTTP 方法：GET
- 完整路径：`/wms/supplier/{id}`
- 权限标识：`wms:supplier:query`
- 建议角色：仓库管理员
- 处理流程：
  1. `IWmsSupplierService.selectSupplierById(id)` → `WmsSupplierMapper.selectSupplierById`；
  2. 返回 `AjaxResult.success(supplier)`。
- 按序异常：无业务异常。

#### 3.5.3 新增供应商

- HTTP 方法：POST
- 完整路径：`/wms/supplier`
- 权限标识：`wms:supplier:add`
- 建议角色：仓库管理员
- 请求体：`WmsSupplier`（`@Validated`）
- 处理流程：
  1. 参数校验；
  2. `IWmsSupplierService.insertSupplier(supplier)`：校验供应商编码唯一 → 填充创建信息 → `WmsSupplierMapper.insertSupplier`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `供应商编码已存在，请重新输入`。

#### 3.5.4 修改供应商

- HTTP 方法：PUT
- 完整路径：`/wms/supplier`
- 权限标识：`wms:supplier:edit`
- 建议角色：仓库管理员
- 请求体：`WmsSupplier`（`@Validated`，`id` 必填）
- 处理流程：同 3.5.3，编码唯一校验排除自身，最后 `WmsSupplierMapper.updateSupplier`。
- 按序异常：
  1. 参数校验失败；
  2. `供应商编码已存在，请重新输入`。

#### 3.5.5 删除供应商

- HTTP 方法：DELETE
- 完整路径：`/wms/supplier/{ids}`
- 权限标识：`wms:supplier:remove`
- 建议角色：仓库管理员
- 路径参数：`ids`，多个以逗号分隔
- 处理流程：
  1. 拆分 `ids`；
  2. 逐个 `IWmsSupplierService.deleteSupplierById(id)` → `WmsSupplierMapper.deleteSupplierById`；
  3. 返回 `AjaxResult.success()`。
- 按序异常：无显式业务异常；被预约单引用时由数据库外键约束拦截。

---

## 4. 采购入库（2.1 ~ 2.6）

### 4.1 整体流程图

```mermaid
flowchart TD
    S([开始]) --> A1[采购员创建到货预约单<br/>wms_asn + wms_asn_detail<br/>状态 1 待收货]
    A1 --> A2[收货员登记收货<br/>wms_receive + wms_receive_detail<br/>按 asnDetailId 逐条登记实收量]
    A2 --> A3{实收 ≠ 预期?}
    A3 -- 是 --> A4[必须填写 diffReason<br/>否则拒绝]
    A3 -- 否 --> A5
    A4 --> A5[生成收货单号<br/>收货单状态 1 待质检<br/>预约单状态 1 → 2 已收货]
    A5 --> B1[质检员提交质检<br/>wms_qc_record<br/>合格数 + 不合格数 = 实收数]
    B1 --> B2{合格数 > 0?}
    B2 -- 是 --> B3[生成上架任务<br/>wms_putaway_task 状态 1 待上架<br/>来源类型=收货单]
    B2 -- 否 --> B4
    B3 --> B4{是否存在上架任务?}
    B4 -- 是 --> B5[收货单状态 1 → 2 已质检]
    B4 -- 否 --> B6[收货单状态 1 → 3 已完成]
    B5 --> C1[上架员领取任务<br/>状态 1 → 2 上架中，记录领取人]
    C1 --> C2[上架员完成任务<br/>指定目标库位 actualLoc]
    C2 --> C3[锁定来源收货单<br/>校验状态允许上架<br/>校验库位启用且属同一仓库]
    C3 --> C4[IWmsStockService.increase<br/>wms_stock qty +n<br/>wms_stock_log 类型 1]
    C4 --> C5[任务状态 2 → 3 已上架]
    C5 --> C6{来源单下还有未完成任务?}
    C6 -- 是 --> E([结束])
    C6 -- 否 --> C7[收货单状态 2 → 3 已完成]
    C7 --> E
```

**关键节点职责**

1. 创建预约单：校验仓库、供应商、每个 SKU 存在，写主表与明细，状态置 1；此时不动库存。
2. 收货：锁定预约单，明细必须一一覆盖预约明细且不可重复，有差异必须填原因；写收货单与明细，预约单推进到 2。
3. 质检：锁定收货单，明细必须完整覆盖收货明细；每条写质检记录；合格数 > 0 时按合格数生成上架任务；无任何上架任务则收货单直接完成。
4. 领取：抢占任务（状态 1 → 2 并写入领取人），保证一单一人。
5. 完成上架：锁定来源收货单并推导仓库 → 校验库位 → 先加库存与流水 → 再推进任务 → 最后按剩余任务数决定是否完成来源单，全部在同一事务。

**按序异常（整条链路）**

1. 创建预约单：`仓库不存在` → `供应商不存在` → `SKU不存在`。
2. 收货：`预约单不存在` → `预约单状态不允许收货` → `收货明细不能重复` → `收货明细必须完整覆盖预约明细` → `收货明细不属于预约单` → `存在数量差异时必须填写差异原因` → `预约单状态更新失败`。
3. 质检：`收货单不存在` → `收货单状态不允许质检` → `质检明细不能重复` → `质检明细必须完整覆盖收货明细` → `质检明细不属于收货单` → `质检数量之和必须等于实收数量` → `不合格处理方式只能为退货或报废` → `收货单状态更新失败`。
4. 领取：`上架任务不存在` → `上架任务状态不允许领取` → `上架任务领取失败`（并发下被他人先领取）。
5. 完成上架：`上架任务不存在` → `上架任务状态不允许完成` → `只能由领取人完成上架` → `收货单不存在` / `退货单不存在` → `收货单状态不允许上架` / `退货单状态不允许上架` → `上架任务来源类型无效` → `库位不存在或已停用` → `库位不属于来源仓库` → 库存层 `库存新增失败` / `库存更新失败` → `上架任务状态更新失败` → `收货单状态更新失败` / `退货单状态更新失败`。

### 4.2 wms_asn 到货预约单

**业务流程**：采购员按采购订单创建到货预约，指明仓库、供应商、预计到货时间与明细（SKU、预期数、批次）。预约单是收货的唯一依据，收货后状态变为已收货。

#### 4.2.1 创建到货预约单

- HTTP 方法：POST
- 完整路径：`/wms/asn`
- 权限标识：`wms:asn:add`
- 建议角色：采购员
- 请求体：`WmsAsnCreateRequest`（`supplierId`、`warehouseId`、`expectArrive` 必填；`details[]` 每项 `itemId`、`expectQty` 必填，`batchNo` 可选）
- 处理流程：
  1. 参数校验；
  2. 调用 `IWmsAsnService.createAsn(request, username)`：校验仓库存在 → 校验供应商存在 → 逐条校验 SKU 存在 → `WmsNoGenerator` 生成预约单号 → `WmsAsnMapper.insertAsn`（状态 1）→ `WmsAsnDetailMapper.batchInsert`；
  3. 返回 `AjaxResult.success(asnNo)`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库不存在`；
  3. `供应商不存在`；
  4. `SKU不存在`。

#### 4.2.2 预约单列表

- HTTP 方法：GET
- 完整路径：`/wms/asn/list`
- 权限标识：`wms:asn:list`
- 建议角色：采购员、收货员、仓库管理员
- 处理流程：`startPage()` → `IWmsAsnService.selectAsnList(query)` → `WmsAsnMapper.selectAsnList`（每条附带明细）→ `TableDataInfo`。
- 按序异常：无业务异常。

#### 4.2.3 预约单详情

- HTTP 方法：GET
- 完整路径：`/wms/asn/{id}`
- 权限标识：`wms:asn:query`
- 建议角色：采购员、收货员
- 处理流程：`IWmsAsnService.selectAsnById(id)` → 主表 + 明细 → `AjaxResult.success(asn)`。
- 按序异常：无业务异常（不存在时 `data` 为 `null`）。

### 4.3 wms_asn_detail 预约明细（无独立接口）

- 对应 Service：`IWmsAsnService.createAsn / selectAsnById / selectAsnList`，明细随主表一起写入与读取。
- 对应 Mapper：`WmsAsnDetailMapper.batchInsert(asnDetails)`、`WmsAsnDetailMapper.selectDetailsByAsnNo(asnNo)`；收货时由 `WmsReceiveServiceImpl` 通过 `selectDetailsByAsnNo` 读取并校验覆盖关系。
- 业务规则：`expect_qty` 为预期到货数；`batch_no` 为空串表示不按批次管理；收货明细必须按 `asn_detail_id` 一一覆盖，不允许遗漏或重复。

### 4.4 wms_receive 收货单

**业务流程**：货物到场后收货员按预约单逐条登记实收数，系统生成收货单（状态 1 待质检）并把预约单推进到已收货。实收与预期不一致必须填写差异原因。

#### 4.4.1 创建收货单

- HTTP 方法：POST
- 完整路径：`/wms/receive`
- 权限标识：`wms:receive:add`
- 建议角色：收货员
- 请求体：`WmsReceiveCreateRequest`（`asnNo` 必填；`details[]` 每项 `asnDetailId`、`receivedQty` 必填，`diffReason` 差异时必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsReceiveService.createReceive(request, username)`：`WmsAsnMapper.selectByNoForUpdate` 锁定预约单 → 校验状态为 1 → 校验明细不重复、完整覆盖、属于该预约单 → 存在数量差异时校验差异原因 → 生成收货单号 → 写收货单与明细（状态 1）→ `WmsAsnMapper.updateStatus(asnNo, 1 → 2)`；
  3. 返回 `AjaxResult.success(receiveNo)`。
- 按序异常：
  1. 参数校验失败；
  2. `预约单不存在`；
  3. `预约单状态不允许收货`；
  4. `收货明细不能重复`；
  5. `收货明细必须完整覆盖预约明细`；
  6. `收货明细不属于预约单`；
  7. `存在数量差异时必须填写差异原因`；
  8. `预约单状态更新失败`。

#### 4.4.2 收货单列表

- HTTP 方法：GET
- 完整路径：`/wms/receive/list`
- 权限标识：`wms:receive:list`
- 建议角色：收货员、质检员、仓库管理员
- 处理流程：`startPage()` → `IWmsReceiveService.selectReceiveList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 4.4.3 收货单详情

- HTTP 方法：GET
- 完整路径：`/wms/receive/{id}`
- 权限标识：`wms:receive:query`
- 建议角色：收货员、质检员
- 处理流程：`IWmsReceiveService.selectReceiveById(id)` → 主表 + 明细 → `AjaxResult.success(receive)`。
- 按序异常：无业务异常。

### 4.5 wms_receive_detail 收货明细（无独立接口）

- 对应 Service：`IWmsReceiveService.createReceive / selectReceiveById`；质检时由 `WmsQcServiceImpl` 读取并校验覆盖关系。
- 对应 Mapper：`WmsReceiveDetailMapper.batchInsert(receiveDetails)`、`WmsReceiveDetailMapper.selectDetailsByReceiveNo(receiveNo)`。
- 业务规则：`received_qty` 是后续质检与上架的数量基准；`diff_reason` 仅在有差异时写入。

### 4.6 wms_qc_record 质检记录

**业务流程**：质检员针对一张收货单一次性提交全部明细的质检结果（合格数、不合格数、不合格处理方式），系统逐条写质检记录，按合格数生成上架任务；不合格数量处理方式只能是退货或报废（不进入上架）。

#### 4.6.1 提交质检

- HTTP 方法：POST
- 完整路径：`/wms/qc`
- 权限标识：`wms:qc:add`
- 建议角色：质检员
- 请求体：`WmsQcSubmitRequest`（`receiveNo` 必填；`records[]` 每项 `receiveDetailId`、`qualifiedQty`、`unqualifiedQty` 必填，`handleType` 在有不合格数时必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsQcService.submitQc(request, username)`：锁定收货单 → 校验状态为 1 → 校验明细不重复、完整覆盖、属于该收货单 → 每条校验 `合格数 + 不合格数 = 实收数`、不合格数 > 0 时处理方式合法 → 逐条生成质检单号并 `WmsQcRecordMapper.insertQcRecord` → 合格数 > 0 时生成上架任务（`WmsPutawayTaskMapper.insertTask`，状态 1，数量 = 合格数）→ 有任务则收货单 1 → 2，否则 1 → 3；
  3. 返回 `AjaxResult.success(WmsQcResult{qcNos, taskNos})`。
- 按序异常：
  1. 参数校验失败；
  2. `收货单不存在`；
  3. `收货单状态不允许质检`；
  4. `质检明细不能重复`；
  5. `质检明细必须完整覆盖收货明细`；
  6. `质检明细不属于收货单`；
  7. `质检数量之和必须等于实收数量`；
  8. `不合格处理方式只能为退货或报废`；
  9. `收货单状态更新失败`。

#### 4.6.2 质检记录列表

- HTTP 方法：GET
- 完整路径：`/wms/qc/list`
- 权限标识：`wms:qc:list`
- 建议角色：质检员、仓库管理员
- 处理流程：`startPage()` → `IWmsQcService.selectQcRecordList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 4.6.3 质检记录详情

- HTTP 方法：GET
- 完整路径：`/wms/qc/{id}`
- 权限标识：`wms:qc:query`
- 建议角色：质检员
- 处理流程：`IWmsQcService.selectQcRecordById(id)` → `AjaxResult.success(record)`。
- 按序异常：无业务异常。

### 4.7 wms_putaway_task 上架任务

**业务流程**：质检（或退货验货）产出上架任务，上架员先领取再完成。完成时指定目标库位，系统先增加库存与流水，再推进任务与来源单。一张来源单下全部任务完成，来源单才进入已完成。

#### 4.7.1 上架任务列表

- HTTP 方法：GET
- 完整路径：`/wms/putaway/list`
- 权限标识：`wms:putaway:list`
- 建议角色：上架员、仓库管理员
- 处理流程：`startPage()` → `IWmsPutawayService.selectTaskList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 4.7.2 上架任务详情

- HTTP 方法：GET
- 完整路径：`/wms/putaway/{id}`
- 权限标识：`wms:putaway:query`
- 建议角色：上架员
- 处理流程：`IWmsPutawayService.selectTaskById(id)` → `AjaxResult.success(task)`。
- 按序异常：无业务异常。

#### 4.7.3 领取上架任务

- HTTP 方法：PUT
- 完整路径：`/wms/putaway/{taskNo}/claim`
- 权限标识：`wms:putaway:edit`
- 建议角色：上架员
- 路径参数：`taskNo`
- 处理流程：
  1. `IWmsPutawayService.claimTask(taskNo, username)`：查询任务 → 校验状态为 1 → `WmsPutawayTaskMapper.claimTask(taskNo, username, 1 → 2)`，影响行数 ≠ 1 即领取失败（并发被他人抢先）；
  2. 返回 `AjaxResult.success(WmsPutawayResult)`。
- 按序异常：
  1. `上架任务不存在`；
  2. `上架任务状态不允许领取`；
  3. `上架任务领取失败`。

#### 4.7.4 完成上架

- HTTP 方法：PUT
- 完整路径：`/wms/putaway/{taskNo}/complete`
- 权限标识：`wms:putaway:edit`
- 建议角色：上架员
- 路径参数：`taskNo`；请求体：`WmsPutawayCompleteRequest`（`actualLoc` 目标库位编码，必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsPutawayService.completeTask(taskNo, request, username)`：查询任务 → 校验状态为 2 → 校验当前用户为领取人 → 按来源类型锁定来源单（收货单 / 退货单）并校验其状态允许上架，得到仓库 ID → 校验目标库位存在、启用且属于该仓库 → `IWmsStockService.increase`（库存 +n，流水类型 1）→ `WmsPutawayTaskMapper.completeTask`（状态 2 → 3，写入实际库位）→ 若来源单下无未完成任务则完成来源单（状态 → 3）；
  3. 返回 `AjaxResult.success(WmsPutawayResult{taskNo, status, sourceType, sourceNo, sourceStatus})`。
- 按序异常：
  1. 参数校验失败；
  2. `上架任务不存在`；
  3. `上架任务状态不允许完成`；
  4. `只能由领取人完成上架`；
  5. `收货单不存在` / `退货单不存在`；
  6. `收货单状态不允许上架` / `退货单状态不允许上架`；
  7. `上架任务来源类型无效`；
  8. `库位不存在或已停用`；
  9. `库位不属于来源仓库`；
  10. `库存新增失败` / `库存更新失败`（库存层并发冲突）；
  11. `上架任务状态更新失败`；
  12. `收货单状态更新失败` / `退货单状态更新失败`。

---

## 5. 退货入库（2.7）

### 5.1 整体流程图

```mermaid
flowchart TD
    S([开始]) --> A1[退货处理员创建退货单<br/>wms_return_in<br/>状态 1 待验货]
    A1 --> A2{逐条校验 SKU}
    A2 --> B1[退货处理员提交验货<br/>grade 1 可再售 / 2 报损]
    B1 --> B2[锁定退货单<br/>校验状态为 1]
    B2 --> B3[写明细验货等级与备注]
    B3 --> B4{可再售?}
    B4 -- 是 --> B5[生成上架任务<br/>来源类型=退货单，状态 1]
    B4 -- 否 --> B6
    B5 --> B6[退货单状态 1 → 2 已验货]
    B6 --> C1[上架员领取 → 完成<br/>复用 4.7 流程]
    C1 --> C2[wms_stock qty +n<br/>wms_stock_log 类型 1]
    C2 --> C3[全部任务完成<br/>退货单状态 2 → 3 已完成]
    C3 --> E([结束])
```

**按序异常**

1. 创建退货单：`仓库不存在或已停用` → `SKU不存在或已停用`。
2. 提交验货：`退货单不存在` → `退货单状态不允许验货` → `验货等级只能为可再售或报损` → `退货单验货失败`（明细或主表更新影响行数异常）。
3. 上架：同 4.1 第 5 条。

### 5.2 wms_return_in 退货单

**业务流程**：客户退回货物入库。退货处理员登记退货单（快递单号、仓库、原单号、明细），验货后判定可再售或报损；可再售部分生成上架任务进入库存，报损部分不进入库存。

#### 5.2.1 创建退货单

- HTTP 方法：POST
- 完整路径：`/wms/return-in`
- 权限标识：`wms:return:add`
- 建议角色：退货处理员
- 请求体：`WmsReturnCreateRequest`（`trackingNo`、`warehouseId` 必填；`items[]` 每项 `itemId`、`qty` 必填，`batchNo`、`returnReason` 可选）
- 处理流程：
  1. 参数校验；
  2. `IWmsReturnService.createReturn(request, username)`：校验仓库存在且启用 → 逐条校验 SKU 存在且启用 → 生成退货单号 → 写退货单与明细（状态 1）；
  3. 返回 `AjaxResult.success(returnNo)`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库不存在或已停用`；
  3. `SKU不存在或已停用`。

#### 5.2.2 退货单列表

- HTTP 方法：GET
- 完整路径：`/wms/return-in/list`
- 权限标识：`wms:return:list`
- 建议角色：退货处理员、仓库管理员
- 处理流程：`startPage()` → `IWmsReturnService.selectReturnList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 5.2.3 退货单详情

- HTTP 方法：GET
- 完整路径：`/wms/return-in/{id}`
- 权限标识：`wms:return:query`
- 建议角色：退货处理员
- 处理流程：`IWmsReturnService.selectReturnById(id)` → 主表 + 明细 → `AjaxResult.success(returnIn)`。
- 按序异常：无业务异常。

#### 5.2.4 提交验货

- HTTP 方法：PUT
- 完整路径：`/wms/return-in/{returnNo}/inspect`
- 权限标识：`wms:return:edit`
- 建议角色：退货处理员
- 路径参数：`returnNo`；请求体：`WmsReturnInspectRequest`（`grade` 必填：1 可再售 / 2 报损；`remark` 可选）
- 处理流程：
  1. 参数校验；
  2. `IWmsReturnService.inspect(returnNo, request, username)`：锁定退货单 → 校验状态为 1 → 校验验货等级合法 → 写明细验货等级与备注 → 可再售时生成上架任务（来源类型 = 退货单）→ 退货单状态 1 → 2；
  3. 返回 `AjaxResult.success(WmsReturnInspectResult{returnNo, taskNo, status})`。
- 按序异常：
  1. 参数校验失败；
  2. `退货单不存在`；
  3. `退货单状态不允许验货`；
  4. `验货等级只能为可再售或报损`；
  5. `退货单验货失败`。

---

## 6. 出库（3.1 ~ 3.6）

### 6.1 整体流程图

```mermaid
flowchart TD
    S([开始]) --> A1[出库专员创建出库单<br/>wms_out_order + wms_out_order_detail<br/>状态 1 待分配]
    A1 --> A2[出库专员触发分配<br/>锁定出库单，状态须为 1]
    A2 --> A3[IWmsStockService.allocate<br/>按物料锁行，指定批次优先<br/>全部可行后统一 locked_qty +n]
    A3 --> A4{存在缺货?}
    A4 -- 是 --> A5[缺货标记 = 1<br/>订单仍为 1，返回缺货明细]
    A4 -- 否 --> A6[按库位/批次生成拣货任务<br/>wms_pick_task 状态 1 待拣<br/>订单状态 1 → 2 已分配]
    A5 --> A7[出库专员可取消订单<br/>或补货后重新分配]
    A6 --> B1[波次调度员生成波次<br/>wms_wave 状态 1 待拣货<br/>订单须为 2，拣货任务挂到波次]
    B1 --> C1[拣货员开始任务<br/>任务 1 → 2，记录拣货人<br/>订单 2 → 3 拣货中，波次 1 → 2]
    C1 --> C2[拣货员完成任务<br/>实拣 = 应拣<br/>任务 2 → 3]
    C2 --> C3{订单下任务全部完成?}
    C3 -- 是 --> C4[生成整单复核任务<br/>wms_check_task 状态 1<br/>订单 3 → 4 待复核]
    C3 -- 否 --> C5
    C4 --> C5{波次下任务全部完成?}
    C5 -- 是 --> C6[波次 2 → 3 已完成]
    C5 -- 否 --> D1
    C6 --> D1[复核员提交复核<br/>实复 = 应复 → 任务 2，订单 4 → 5<br/>不一致需填说明，任务 → 3 异常，订单停留 4]
    D1 --> E1[发运员登记发运<br/>订单须为 5，复核异常不可发]
    E1 --> E2[IWmsStockService.ship<br/>qty 与 locked_qty 同减<br/>wms_stock_log 类型 2]
    E2 --> E3[写 wms_ship 每包裹一条<br/>订单 5 → 6 已发货]
    E3 --> E([结束])
    A7 --> X[释放未发运任务的 locked_qty<br/>取消待拣任务<br/>订单 → 7 已取消]
```

**关键节点职责**

1. 创建出库单：只写单据，不动库存。
2. 分配：锁订单 → 库存层按物料 `FOR UPDATE` 锁行、指定批次优先、所有需求共享每行余量 → 任一明细缺货即整体不分配并打缺货标记 → 全部可行后统一加 `locked_qty` → 按库位/批次生成拣货任务并带排序号。
3. 生成波次：订单必须已分配且仍有未挂波次的拣货任务；任务挂到波次后才能开始拣货。
4. 开始/完成拣货：抢占任务并记录拣货人；完成时实拣必须等于应拣；订单下全部任务完成生成整单复核任务；波次下全部任务完成则波次完成。
5. 复核：一致则订单进入已复核；不一致必须填说明，任务标异常，订单停留在待复核。
6. 发运：先扣库存（`qty` 与 `locked_qty` 同减，流水类型 2），再写发运单，最后订单置已发货。
7. 取消：未发货即可取消；把未发运任务占用的 `locked_qty` 全部释放，取消待拣任务，订单置已取消。

**按序异常（整条链路）**

1. 创建出库单：`仓库不存在或已停用` → `SKU不存在或已停用`。
2. 分配：`出库单不存在` → `出库单状态不允许分配` → `出库单明细为空` → 库存层 `库存分配命令不能为空` / `库存分配明细不能为空` / `分配物料不能为空` → 缺货（不抛异常，返回 `success=false` 与 `shortages`）→ `库存分配失败` → `缺货标记更新失败` → `出库单状态更新失败`。
3. 取消：`出库单不存在` → `已发货订单不能取消` → `出库单已取消` → 库存层 `库存释放失败` → `出库单取消失败`。
4. 生成波次：`仓库不存在或已停用` → `出库单不存在` → `订单不属于所选仓库` → `订单状态不允许生成波次` → `订单没有可加入波次的拣货任务` → `拣货任务加入波次失败`。
5. 开始拣货：`拣货任务不存在` → `拣货任务状态不允许开始` → `拣货任务未加入波次` → `出库单不存在` → `出库单状态不允许拣货` → `拣货任务开始失败` → `出库单状态更新失败` → `波次不存在` → `波次状态更新失败`。
6. 完成拣货：`拣货任务不存在` → `拣货任务状态不允许完成` → `只能由拣货人完成任务` → `实拣数量必须等于应拣数量` → `拣货任务完成失败` → `出库单不存在` → `出库单状态更新失败` → `波次不存在` → `波次状态更新失败`。
7. 提交复核：`复核任务不存在` → `复核任务状态不允许复核` → `出库单不存在` → `订单非待复核` → `数量不一致时必须填写异常说明` → `复核提交失败` → `出库单状态更新失败`。
8. 发运：`出库单不存在` → `订单已发运，请勿重复发运` → `订单已取消` → `复核异常，不能发货` → `订单非已复核` → `运单号重复：xxx`（请求内或库内已存在）→ `订单没有可发货的拣货任务` → 库存层 `出库单号不能为空` / `库存发运失败` → `发运单保存失败` → `出库单状态更新失败`。

### 6.2 wms_out_order 出库单

**业务流程**：出库专员创建出库单（收件人、优先级、期望发运日、明细），随后分配库存。分配成功进入已分配并产出拣货任务；缺货则打缺货标记停留待分配。未发货前可取消。

#### 6.2.1 创建出库单

- HTTP 方法：POST
- 完整路径：`/wms/out-order`
- 权限标识：`wms:out:add`
- 建议角色：出库专员
- 请求体：`WmsOutOrderCreateRequest`（`warehouseId`、`receiverName`、`receiverPhone`、`receiverAddress` 必填；`extOrderNo`、`priority`、`expectShipDate` 可选；`details[]` 每项 `itemId`、`orderQty` 必填，`batchNo` 可选）
- 处理流程：
  1. 参数校验；
  2. `IWmsOutOrderService.createOrder(request, username)`：校验仓库存在且启用 → 逐条校验 SKU 存在且启用 → 生成出库单号 → 写出库单（状态 1）与明细；
  3. 返回 `AjaxResult.success(orderNo)`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库不存在或已停用`；
  3. `SKU不存在或已停用`。

#### 6.2.2 出库单列表

- HTTP 方法：GET
- 完整路径：`/wms/out-order/list`
- 权限标识：`wms:out:list`
- 建议角色：出库专员、波次调度员、复核员、发运员、仓库管理员
- 处理流程：`startPage()` → `IWmsOutOrderService.selectOrderList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 6.2.3 出库单详情

- HTTP 方法：GET
- 完整路径：`/wms/out-order/{id}`
- 权限标识：`wms:out:query`
- 建议角色：出库专员、波次调度员
- 处理流程：`IWmsOutOrderService.selectOrderById(id)` → 主表 + 明细 → `AjaxResult.success(order)`。
- 按序异常：无业务异常。

#### 6.2.4 分配库存

- HTTP 方法：POST
- 完整路径：`/wms/out-order/{orderNo}/allocate`
- 权限标识：`wms:out:edit`
- 建议角色：出库专员
- 路径参数：`orderNo`
- 处理流程：
  1. `IWmsOutOrderService.allocate(orderNo)`：`selectByNoForUpdate` 锁定订单 → 校验状态为 1 → 读取明细（为空即拒绝）→ 组装 `WmsStockAllocateCommand`（每条明细：detailId、itemId、batchNo、qty=orderQty）→ `IWmsStockService.allocate`：按物料锁可用库存行，指定批次的需求优先，所有需求共享每行余量；任一明细不足则返回缺货清单且不加锁定量，全部可行后统一 `increaseLockedQty`；
  2. 缺货：更新 `shortage_flag = 1`，返回 `success=false`、`shortages`，订单仍为 1；
  3. 成功：按每条分配结果生成拣货任务（`JH` 单号，状态 1，`sort_no` 递增）→ 缺货标记置 0 → 订单状态 1 → 2；
  4. 返回 `AjaxResult.success(WmsOutAllocateResult{orderNo, success, status, shortageFlag, shortages, tasks})`。
- 按序异常：
  1. `出库单不存在`；
  2. `出库单状态不允许分配`；
  3. `出库单明细为空`；
  4. `库存分配命令不能为空` / `库存分配明细不能为空` / `分配物料不能为空`；
  5. `库存分配失败`（并发下锁定量更新冲突）；
  6. `缺货标记更新失败`；
  7. `出库单状态更新失败`。

#### 6.2.5 取消出库单

- HTTP 方法：PUT
- 完整路径：`/wms/out-order/{orderNo}/cancel`
- 权限标识：`wms:out:edit`
- 建议角色：出库专员
- 路径参数：`orderNo`
- 处理流程：
  1. `IWmsOutOrderService.cancel(orderNo)`：锁定订单 → 已发货拒绝 → 已取消拒绝 → 汇总所有未发运（状态 1/2/3）拣货任务的占用 → `IWmsStockService.release` 释放 `locked_qty` → `cancelPendingByOrder` 取消待拣任务 → 订单状态 → 7；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `出库单不存在`；
  2. `已发货订单不能取消`；
  3. `出库单已取消`；
  4. `库存释放失败`；
  5. `出库单取消失败`。

### 6.3 wms_out_order_detail 出库明细（无独立接口）

- 对应 Service：`IWmsOutOrderService.createOrder / selectOrderById / allocate`。
- 对应 Mapper：`WmsOutOrderDetailMapper.batchInsert(details)`、`WmsOutOrderDetailMapper.selectByOrderNo(orderNo)`。
- 业务规则：`order_qty` 为需求量，分配时整条明细要么满足要么计入缺货；`batch_no` 为空表示不指定批次。

### 6.4 wms_wave 波次

**业务流程**：波次调度员把同一仓库内多张已分配订单的拣货任务合成一个波次，拣货员按波次作业。全部任务完成后波次完成。

#### 6.4.1 生成波次

- HTTP 方法：POST
- 完整路径：`/wms/wave`
- 权限标识：`wms:wave:add`
- 建议角色：波次调度员
- 请求体：`WmsWaveCreateRequest`（`warehouseId`、`orderNos[]` 必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsWaveService.createWave(request, username)`：校验仓库启用 → 订单号去重后逐单校验存在、属该仓库、状态为 2、仍有未挂波次的拣货任务 → 生成波次号（`BC`），写波次（状态 1）→ 逐单 `assignWaveByOrder` 把拣货任务挂到波次；
  3. 返回 `AjaxResult.success(waveNo)`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库不存在或已停用`；
  3. `出库单不存在`；
  4. `订单不属于所选仓库`；
  5. `订单状态不允许生成波次`；
  6. `订单没有可加入波次的拣货任务`；
  7. `拣货任务加入波次失败`。

#### 6.4.2 波次列表

- HTTP 方法：GET
- 完整路径：`/wms/wave/list`
- 权限标识：`wms:wave:list`
- 建议角色：波次调度员、拣货员、仓库管理员
- 处理流程：`startPage()` → `IWmsWaveService.selectWaveList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 6.4.3 波次详情

- HTTP 方法：GET
- 完整路径：`/wms/wave/{id}`
- 权限标识：`wms:wave:query`
- 建议角色：波次调度员、拣货员
- 处理流程：`IWmsWaveService.getWave(id)` → `AjaxResult.success(wave)`。
- 按序异常：无业务异常。

### 6.5 wms_pick_task 拣货任务

**业务流程**：分配按库位/批次拆出拣货任务；任务挂到波次后，拣货员开始（记录拣货人）并完成（实拣 = 应拣）。订单下全部任务完成生成整单复核任务，波次下全部任务完成则波次完成。

#### 6.5.1 拣货任务列表

- HTTP 方法：GET
- 完整路径：`/wms/pick-task/list`
- 权限标识：`wms:pick:list`
- 建议角色：拣货员、波次调度员、复核员
- 处理流程：`startPage()` → `IWmsPickTaskService.selectTaskList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 6.5.2 拣货任务详情

- HTTP 方法：GET
- 完整路径：`/wms/pick-task/{id}`
- 权限标识：`wms:pick:query`
- 建议角色：拣货员
- 处理流程：`IWmsPickTaskService.selectTaskById(id)` → `AjaxResult.success(task)`。
- 按序异常：无业务异常。

#### 6.5.3 开始拣货

- HTTP 方法：PUT
- 完整路径：`/wms/pick-task/{taskNo}/start`
- 权限标识：`wms:pick:edit`
- 建议角色：拣货员
- 路径参数：`taskNo`
- 处理流程：
  1. `IWmsPickTaskService.start(taskNo, username)`：锁定任务 → 校验状态为 1 → 校验已挂波次 → 锁定出库单，状态须为 2 或 3 → `startTask`（状态 1 → 2，写拣货人）→ 订单为 2 时推进到 3 → 锁定波次，状态为 1 时推进到 2；
  2. 返回 `AjaxResult.success(WmsPickResult{taskNo, orderStatus})`。
- 按序异常：
  1. `拣货任务不存在`；
  2. `拣货任务状态不允许开始`；
  3. `拣货任务未加入波次`；
  4. `出库单不存在`；
  5. `出库单状态不允许拣货`；
  6. `拣货任务开始失败`；
  7. `出库单状态更新失败`；
  8. `波次不存在`；
  9. `波次状态更新失败`。

#### 6.5.4 完成拣货

- HTTP 方法：PUT
- 完整路径：`/wms/pick-task/{taskNo}/complete`
- 权限标识：`wms:pick:edit`
- 建议角色：拣货员
- 路径参数：`taskNo`；请求体：`WmsPickCompleteRequest`（`pickedQty` 必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsPickTaskService.complete(taskNo, pickedQty, username)`：锁定任务 → 状态须为 2 → 当前用户须为拣货人 → 实拣须等于应拣 → `completeTask`（状态 2 → 3）→ 锁定订单；订单下无未完成任务则生成整单复核任务（`FH` 单号，`check_qty` = 订单已完成拣货量之和，状态 1）并把订单推进到 4 → 锁定波次；波次下无未完成任务则波次推进到 3；
  3. 返回 `AjaxResult.success(WmsPickResult{taskNo, orderStatus, checkNo})`。
- 按序异常：
  1. 参数校验失败；
  2. `拣货任务不存在`；
  3. `拣货任务状态不允许完成`；
  4. `只能由拣货人完成任务`；
  5. `实拣数量必须等于应拣数量`；
  6. `拣货任务完成失败`；
  7. `出库单不存在`；
  8. `出库单状态更新失败`；
  9. `波次不存在`；
  10. `波次状态更新失败`。

### 6.6 wms_check_task 复核任务

**业务流程**：订单全部拣货完成后自动生成一条整单复核任务。复核员清点实物，数量一致则订单进入已复核；不一致必须填写异常说明，任务标异常，订单停留在待复核等待处理。

#### 6.6.1 复核任务列表

- HTTP 方法：GET
- 完整路径：`/wms/check-task/list`
- 权限标识：`wms:check:list`
- 建议角色：复核员、仓库管理员
- 处理流程：`startPage()` → `IWmsCheckTaskService.selectTaskList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 6.6.2 复核任务详情

- HTTP 方法：GET
- 完整路径：`/wms/check-task/{id}`
- 权限标识：`wms:check:query`
- 建议角色：复核员
- 处理流程：`IWmsCheckTaskService.selectTaskById(id)` → `AjaxResult.success(task)`。
- 按序异常：无业务异常。

#### 6.6.3 提交复核

- HTTP 方法：PUT
- 完整路径：`/wms/check-task/{checkNo}/submit`
- 权限标识：`wms:check:edit`
- 建议角色：复核员
- 路径参数：`checkNo`；请求体：`WmsCheckSubmitRequest`（`actualQty` 必填；`remark` 数量不一致时必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsCheckTaskService.submit(checkNo, actualQty, remark, username)`：锁定任务 → 状态须为 1 → 锁定订单，状态须为 4 → 不一致且未填说明即拒绝 → `submitCheckTask`（一致 → 2 已复核，不一致 → 3 异常）→ 一致时订单推进到 5；
  3. 返回 `AjaxResult.success(WmsCheckResult{checkNo, status, orderStatus})`。
- 按序异常：
  1. 参数校验失败；
  2. `复核任务不存在`；
  3. `复核任务状态不允许复核`；
  4. `出库单不存在`；
  5. `订单非待复核`；
  6. `数量不一致时必须填写异常说明`；
  7. `复核提交失败`；
  8. `出库单状态更新失败`。

### 6.7 wms_ship 发运单

**业务流程**：发运员按订单登记包裹（承运商、运单号、重量）。提交时先扣减库存（可用量与锁定量同减，写发运出库流水），再写发运单，最后订单置已发货。复核异常的订单不允许发运。

#### 6.7.1 发运登记

- HTTP 方法：POST
- 完整路径：`/wms/ship`
- 权限标识：`wms:ship:add`
- 建议角色：发运员
- 请求体：`WmsShipCreateRequest`（`orderNo`、`packages[]` 必填；每个包裹 `trackingNo` 必填，`carrier`、`weight` 可选）
- 处理流程：
  1. 参数校验；
  2. `IWmsShipService.createShip(request, username)`：锁定订单 → 已发货 / 已取消 / 复核异常 / 非已复核逐项拒绝 → 运单号在请求内与库内均不可重复 → 汇总已完成拣货任务的分配 → `IWmsStockService.ship`（`qty`、`locked_qty` 同减，流水类型 2）→ 逐包裹写发运单（`FY` 单号）→ 订单状态 5 → 6；
  3. 返回 `AjaxResult.success(WmsShipResult{shipNos, shipTime})`。
- 按序异常：
  1. 参数校验失败；
  2. `出库单不存在`；
  3. `订单已发运，请勿重复发运`；
  4. `订单已取消`；
  5. `复核异常，不能发货`；
  6. `订单非已复核`；
  7. `运单号重复：xxx`；
  8. `订单没有可发货的拣货任务`；
  9. 库存层 `出库单号不能为空` / `库存发运失败`；
  10. `发运单保存失败`；
  11. `出库单状态更新失败`。

#### 6.7.2 发运单列表

- HTTP 方法：GET
- 完整路径：`/wms/ship/list`
- 权限标识：`wms:ship:list`
- 建议角色：发运员、仓库管理员
- 处理流程：`startPage()` → `IWmsShipService.selectShipList(query)` → `TableDataInfo`。
- 按序异常：无业务异常。

#### 6.7.3 发运单详情

- HTTP 方法：GET
- 完整路径：`/wms/ship/{id}`
- 权限标识：`wms:ship:query`
- 建议角色：发运员
- 处理流程：`IWmsShipService.selectShipById(id)` → `AjaxResult.success(ship)`。
- 按序异常：无业务异常。

---

## 7. 库存域（4.1 ~ 4.4）

库存域的核心不变量：`available_qty = qty - locked_qty`（数据库生成列），`qty` 只能由上架（+）、发运（-）、移库（源 - / 目标 +）、盘点调整（±）改变；`locked_qty` 只能由分配（+）、取消（-）、发运（-）改变；每一次数量变化必须对应一条 `wms_stock_log`。

### 7.1 wms_stock 库存 与 wms_stock_log 库存流水

**业务流程**：库存表按"仓库 + 库位 + SKU + 批次"唯一一行，记录数量、锁定量与冻结状态；流水表记录每次变化的来源（类型、业务单号、操作人、前后数量）。库存没有新增/修改接口，所有变化都由入出库、移库、盘点业务触发；对外只提供查询。

#### 7.1.1 库存列表

- HTTP 方法：GET
- 完整路径：`/wms/stock/list`
- 权限标识：`wms:stock:list`
- 建议角色：库存管理员、出库专员、拣货员、盘点主管、仓库管理员
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsStockService.selectStockList(query)` → `WmsStockMapper.selectStockList`（按仓库、库位、SKU、批次、库存状态过滤）；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 7.1.2 库存详情

- HTTP 方法：GET
- 完整路径：`/wms/stock/{id}`
- 权限标识：`wms:stock:query`
- 建议角色：库存管理员
- 处理流程：`IWmsStockService.selectStockById(id)` → `WmsStockMapper.selectStockById` → `AjaxResult.success(stock)`。
- 按序异常：无业务异常。

#### 7.1.3 库存流水列表

- HTTP 方法：GET
- 完整路径：`/wms/stock/log/list`
- 权限标识：`wms:stock:log`
- 建议角色：库存管理员、仓库管理员
- 处理流程：
  1. `startPage()` 分页；
  2. `IWmsStockService.selectStockLogList(query)` → `WmsStockMapper.selectStockLogList`（按流水类型、业务单号、库位、SKU、时间范围过滤）；
  3. 返回 `TableDataInfo`。
- 按序异常：无业务异常。

#### 7.1.4 库存内部能力（无接口，供其他 Service 调用）

- 对应 Service：`IWmsStockService`
  - `increase(WmsStockChangeCommand)`：上架入库。库位无该 SKU/批次行则 `insertStock`（`qty = n`，`locked_qty = 0`），否则 `increaseQty`；写类型 1 流水。异常：`库存变更命令不能为空` → `库位编码不能为空` → `物料ID不能为空` → `业务单号不能为空` → `库存新增失败` / `库存更新失败`。
  - `allocate(WmsStockAllocateCommand)`：分配。按物料 `selectAvailableForUpdate` 锁行，指定批次优先，所有需求共享每行余量；任一明细不足则返回缺货清单且不改库存；全部可行后统一 `increaseLockedQty`；不写流水（锁定量不是库存变化）。异常：`库存分配命令不能为空` → `库存分配明细不能为空` → `分配物料不能为空` → `库存分配失败`。
  - `release(warehouseId, allocations)`：取消释放。按分配结果逐行 `decreaseLockedQty`；异常 `库存释放失败`。
  - `ship(warehouseId, orderNo, allocations, operator)`：发运扣减。逐行 `qty` 与 `locked_qty` 同减，写类型 2 流水。异常：`出库单号不能为空` → `库存发运失败`。
  - `move(WmsStockMoveCommand)`：移库，见 7.3。
  - `adjust(WmsStockAdjustCommand)`：盘点调整，见 8.2。
- 对应 Mapper：`WmsStockMapper`（`selectForUpdate`、`selectAvailableForUpdate`、`selectByLocationPrefixForUpdate`、`insertStock`、`increaseQty`、`increaseLockedQty`、`decreaseLockedQty`、`decreaseMoveQty`、`updateActualQty`、`insertLog`）。

### 7.2 wms_stock_snapshot 库存快照

**业务流程**：每日（可由定时任务 `wmsStockSnapshotTask` 触发，或库存管理员手工触发）把当天 `wms_stock` 全表按"仓库 + 库位 + SKU + 批次"复制到快照表；同一日期重复生成则覆盖数量（幂等）。快照只读，用于对账与追溯盘点前的账面。

```mermaid
flowchart LR
    A([触发：定时任务 / 手工]) --> B{指定日期?}
    B -- 否 --> C[取当天]
    B -- 是 --> D{日期 = 当天?}
    D -- 否 --> X[拒绝：仅允许生成当天库存快照]
    D -- 是 --> E
    C --> E[INSERT INTO snapshot<br/>SELECT FROM wms_stock<br/>ON DUPLICATE KEY UPDATE qty]
    E --> F[返回影响行数]
```

**按序异常**：参数校验失败（`snapshotDate` 格式非法）→ `仅允许生成当天库存快照` → 数据库层异常（如表空间不足，由全局异常处理器转通用错误）。

#### 7.2.1 生成库存快照

- HTTP 方法：POST
- 完整路径：`/wms/stock-snapshot/generate`
- 权限标识：`wms:snapshot:add`
- 建议角色：库存管理员、系统管理员
- 请求参数：`snapshotDate`（可选，`yyyy-MM-dd`；缺省为当天）
- 处理流程：
  1. 参数校验；
  2. `IWmsStockSnapshotService.generateSnapshot(snapshotDate)`：空则取当天；非当天拒绝；`WmsStockSnapshotMapper.insertOrUpdateFromStock(date)` 一条 SQL 完成 `INSERT ... SELECT ... ON DUPLICATE KEY UPDATE qty = VALUES(qty)`；
  3. 返回 `AjaxResult.success(影响行数)`（MySQL 下新增计 1、更新计 2，仅作参考，不等于快照条数）。
- 按序异常：
  1. 参数校验失败；
  2. `仅允许生成当天库存快照`。

#### 7.2.2 快照列表

- HTTP 方法：GET
- 完整路径：`/wms/stock-snapshot/list`
- 权限标识：`wms:snapshot:list`
- 建议角色：库存管理员、盘点主管
- 处理流程：`startPage()` → `IWmsStockSnapshotService.selectStockSnapshotList(query)`（按日期、仓库、库位前缀、SKU、批次过滤，`id DESC`）→ `TableDataInfo`。
- 按序异常：无业务异常。

#### 7.2.3 快照详情

- HTTP 方法：GET
- 完整路径：`/wms/stock-snapshot/{id}`
- 权限标识：`wms:snapshot:query`
- 建议角色：库存管理员
- 处理流程：`IWmsStockSnapshotService.selectStockSnapshotById(id)` → `AjaxResult.success(snapshot)`。
- 按序异常：无业务异常。

#### 7.2.4 定时任务（无接口）

- 类：`com.ruoyi.wms.task.WmsStockSnapshotTask`（Bean 名 `wmsStockSnapshotTask`），方法 `generate()` 调用 `generateSnapshot(null)`。
- 接入方式：RuoYi「系统监控 → 定时任务」新增任务，调用目标 `wmsStockSnapshotTask.generate`，建议每日 00:00 执行，生成前一日结算后的当天基线。

### 7.3 wms_stock_move 移库单

**业务流程**：库存管理员把某个库位上的一批库存（可指定批次）移到同仓库另一库位。系统在同一事务内：锁定源/目标两行（按库位编码字典序加锁避免死锁）→ 校验源存在、未冻结、可用量足够，目标未冻结 → 源扣减 → 目标新增或累加 → 写类型 3（转出）/ 4（转入）两条流水 → 保存移库单。

```mermaid
flowchart TD
    A([库存管理员提交移库]) --> B[校验仓库启用、SKU 启用]
    B --> C[校验原/目标库位存在且启用]
    C --> D[两库位须属该仓库且不相同]
    D --> E[生成移库单号 YK]
    E --> F[IWmsStockService.move<br/>按编码序锁源行、目标行]
    F --> G{源行存在?}
    G -- 否 --> X1[原库位库存不存在]
    G -- 是 --> H{源行冻结?}
    H -- 是 --> X2[原库位库存已冻结]
    H -- 否 --> I{目标行冻结?}
    I -- 是 --> X3[目标库位库存已冻结]
    I -- 否 --> J{可用量 ≥ 移库量?}
    J -- 否 --> X4[原库位可用库存不足]
    J -- 是 --> K[源行 qty -n<br/>失败 → 原库位库存扣减失败]
    K --> L{目标行存在?}
    L -- 否 --> M[insertStock qty=n]
    L -- 是 --> N[increaseQty +n]
    M & N --> O[写流水 3 转出 / 4 转入]
    O --> P[保存 wms_stock_move]
    P --> Q([结束])
```

**按序异常（整条链路）**：`仓库不存在或已停用` → `SKU不存在或已停用` → `原库位不存在或已停用` → `目标库位不存在或已停用` → `原库位和目标库位必须属于该仓库` → `原库位和目标库位不能相同` → `原库位库存不存在` → `原库位库存已冻结` → `目标库位库存已冻结` → `原库位可用库存不足` → `原库位库存扣减失败` → `目标库位库存新增失败` / `目标库位库存更新失败` → `移库记录保存失败`。

#### 7.3.1 创建移库单

- HTTP 方法：POST
- 完整路径：`/wms/stock-move`
- 权限标识：`wms:move:add`
- 建议角色：库存管理员
- 请求体：`WmsStockMoveCreateRequest`（`warehouseId`、`itemId`、`qty`（≥ 1）、`fromLocation`、`toLocation` 必填；`batchNo` 可选，空表示不按批次）
- 处理流程：
  1. 参数校验；
  2. `IWmsStockMoveService.createMove(request, username)`：校验仓库启用 → 校验 SKU 启用 → `checkLocation(from)` / `checkLocation(to)` 校验库位存在且启用 → 两库位须属该仓库且不相同 → 批次归一为空串 → 生成移库单号（`YK`）→ 组装 `WmsStockMoveCommand` 调 `IWmsStockService.move`（上图 F ~ O）→ 写 `wms_stock_move`（`move_time = now`，`create_by = username`）；
  3. 返回 `AjaxResult.success({"moveNo": ...})`。
- 按序异常：
  1. 参数校验失败（`qty` 为空或 < 1 等）；
  2. `仓库不存在或已停用`；
  3. `SKU不存在或已停用`；
  4. `原库位不存在或已停用`；
  5. `目标库位不存在或已停用`；
  6. `原库位和目标库位必须属于该仓库`；
  7. `原库位和目标库位不能相同`；
  8. `原库位库存不存在`；
  9. `原库位库存已冻结`；
  10. `目标库位库存已冻结`；
  11. `原库位可用库存不足`；
  12. `原库位库存扣减失败`；
  13. `目标库位库存新增失败` / `目标库位库存更新失败`；
  14. `移库记录保存失败`。

#### 7.3.2 移库单列表

- HTTP 方法：GET
- 完整路径：`/wms/stock-move/list`
- 权限标识：`wms:move:list`
- 建议角色：库存管理员、仓库管理员
- 处理流程：`startPage()` → `IWmsStockMoveService.listMoves(query)`（按单号、仓库、SKU、原/目标库位、批次过滤）→ `TableDataInfo`。
- 按序异常：无业务异常。

#### 7.3.3 移库单详情

- HTTP 方法：GET
- 完整路径：`/wms/stock-move/{id}`
- 权限标识：`wms:move:query`
- 建议角色：库存管理员
- 处理流程：`IWmsStockMoveService.getMove(id)` → `AjaxResult.success(move)`。
- 按序异常：无业务异常。

---

## 8. 盘点（5.1 ~ 5.2）

### 8.1 整体流程图

```mermaid
flowchart TD
    A([盘点主管创建盘点计划]) --> A1[校验仓库启用、planType 1全盘/2范围盘<br/>blindFlag 0/1；范围盘必须有库位前缀<br/>wms_inventory_plan 状态 1 待开始]
    A1 --> B[盘点主管开始盘点]
    B --> B1[锁计划行，状态须为 1]
    B1 --> B2[锁范围内全部库存行<br/>selectByLocationPrefixForUpdate]
    B2 --> B3{有库存?}
    B3 -- 否 --> X1[盘点范围内无库存]
    B3 -- 是 --> B4[按库存行生成明细<br/>book_qty = 当前 qty，状态 1 待盘<br/>计划状态 1 → 2 盘点中]
    B4 --> C[盘点员逐条提交实盘数]
    C --> C1[锁计划行 → 锁明细行]
    C1 --> C2{实盘 ≠ 账面?}
    C2 -- 是 --> C3[必须填写差异原因]
    C2 -- 否 --> C4
    C3 --> C4[写 actual_qty、inventory_user/time<br/>diff_qty 由数据库生成<br/>明细 1 → 2 已盘]
    C4 --> D{差异明细?}
    D -- 是 --> E[盘点主管逐条调整库存<br/>锁计划 → 锁明细（须为 2）]
    E --> E1[IWmsStockService.adjust<br/>条件 qty = book_qty 且 locked ≤ actual<br/>qty = actual，写流水 5 盘盈 / 6 盘亏]
    E1 --> E2[明细 2 → 3 已调整]
    D -- 否 --> F
    E2 --> F[盘点主管完成盘点]
    F --> F1{仍有待盘明细?}
    F1 -- 是 --> X2[存在未盘点明细，不能完成盘点]
    F1 -- 否 --> F2{仍有未调整的差异明细?}
    F2 -- 是 --> X3[存在未调整库存的差异明细，不能完成盘点]
    F2 -- 否 --> F3[零差异明细 2 → 3<br/>计划 2 → 3 已完成，写 finish_time]
    A1 -.取消.-> G[计划 1/2 → 4 已取消<br/>已有明细调整库存则拒绝]
    B4 -.取消.-> G
```

**关键节点职责**

1. 创建计划：只写计划头，不生成明细；决定全盘/范围盘与是否盲盘。
2. 开始盘点：锁定范围内全部库存行后把 `qty` 固化为 `book_qty`，保证账面基准一致；计划进入盘点中。
3. 盘点提交：必须先锁计划再锁明细，同一计划串行；盲盘只是读接口隐藏账面数，数据库仍保存真实 `book_qty` 用于差异判断。
4. 差异调整：通过库存层 `updateActualQty` 的 `qty = book_qty AND locked_qty <= actual_qty` 条件防止覆盖盘点期间的并发变化，调整后明细置已调整。
5. 完成盘点：必须全部已盘且差异全部已调整；零差异明细批量置已调整，计划完成。
6. 取消：待开始 / 盘点中可取消；只要有一条明细已调整库存就不允许取消（避免回滚库存）。

**按序异常（整条链路）**

1. 创建计划：`仓库不存在或已停用` → `盘点类型无效` → `盲盘标记无效` → `范围盘点必须指定库位编码前缀` → `盘点计划创建失败`。
2. 开始盘点：`盘点计划不存在` → `盘点计划状态不允许开始` → `盘点范围内无库存` → `盘点明细生成失败` → `盘点计划开始失败`。
3. 盘点提交：`实盘数量不能小于0` → `盘点计划不存在` → `盘点计划不在盘点中` → `盘点明细不存在` → `盘点明细不属于该盘点计划` → `盘点明细已盘点` → `实盘与账面不一致时必须填写差异原因` → `盘点明细提交失败`。
4. 差异调整：`盘点计划不存在` → `盘点计划不在盘点中` → `盘点明细不存在` → `盘点明细不属于该盘点计划` → `仅已盘明细允许调整库存` → `实盘数量为空` → 库存层 `盘点库存不存在` → `账面库存已发生变化，请重新盘点` → `实盘数量小于已锁定数量，请先释放出库预占` → `盘点库存调整失败` → `盘点明细调整失败`。
5. 完成盘点：`盘点计划不存在` → `盘点计划不在盘点中` → `存在未盘点明细，不能完成盘点` → `存在未调整库存的差异明细，不能完成盘点` → `盘点计划完成失败`。
6. 取消盘点：`盘点计划不存在` → `盘点计划状态不允许取消` → `已有明细调整库存，不能取消盘点计划` → `盘点计划取消失败`。

### 8.2 wms_inventory_plan 盘点计划

**业务流程**：盘点主管按仓库创建全盘或范围盘（可盲盘），开始后系统按库存行生成明细并固化账面数；盘点员提交实盘数；差异明细由盘点主管逐条调整库存；全部完成后计划关闭。待开始 / 盘点中可取消。

#### 8.2.1 创建盘点计划

- HTTP 方法：POST
- 完整路径：`/wms/inventory-plan`
- 权限标识：`wms:inventory:add`
- 建议角色：盘点主管
- 请求体：`WmsInventoryPlanCreateRequest`（`warehouseId`、`planType`（1 全盘 / 2 范围盘）、`blindFlag`（0 / 1）必填；`scopePrefix` 范围盘时必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsInventoryPlanService.createPlan(request, username)`：校验仓库启用 → 校验 `planType` 为 1/2 → 校验 `blindFlag` 为 0/1 → 范围盘必须有前缀（`trim`），全盘前缀置 `null` → 生成计划单号（`PD`），状态 1 → `WmsInventoryPlanMapper.insertPlan`；
  3. 返回 `AjaxResult.success({"planNo": ...})`。
- 按序异常：
  1. 参数校验失败；
  2. `仓库不存在或已停用`；
  3. `盘点类型无效`；
  4. `盲盘标记无效`；
  5. `范围盘点必须指定库位编码前缀`；
  6. `盘点计划创建失败`。

#### 8.2.2 盘点计划列表

- HTTP 方法：GET
- 完整路径：`/wms/inventory-plan/list`
- 权限标识：`wms:inventory:list`
- 建议角色：盘点主管、盘点员、库存管理员、仓库管理员
- 处理流程：`startPage()` → `IWmsInventoryPlanService.listPlans(query)`（按计划单号模糊、仓库、类型、状态过滤）→ `TableDataInfo`。
- 按序异常：无业务异常。

#### 8.2.3 盘点计划详情（含明细）

- HTTP 方法：GET
- 完整路径：`/wms/inventory-plan/{id}`
- 权限标识：`wms:inventory:query`
- 建议角色：盘点主管、盘点员
- 处理流程：
  1. `IWmsInventoryPlanService.getPlan(id)`：查计划头 → 加载全部明细；
  2. 盲盘且计划未完成（状态 ≠ 3）时，把每条明细的 `bookQty`、`diffQty` 置 `null` 后返回，避免盘点员看到账面；
  3. 返回 `AjaxResult.success(plan)`。
- 按序异常：无业务异常（不存在时 `data` 为 `null`）。

#### 8.2.4 开始盘点

- HTTP 方法：PUT
- 完整路径：`/wms/inventory-plan/{planNo}/start`
- 权限标识：`wms:inventory:edit`
- 建议角色：盘点主管
- 路径参数：`planNo`
- 处理流程：
  1. `IWmsInventoryPlanService.startPlan(planNo)`：`selectPlanByNoForUpdate` 锁计划 → 状态须为 1 → `WmsStockMapper.selectByLocationPrefixForUpdate(warehouseId, scopePrefix 或 "")` 锁定范围内库存行 → 为空即拒绝 → 按每行生成明细（`book_qty = qty`，状态 1）→ `batchInsertDetails`，条数不符即失败 → 计划状态 1 → 2；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `盘点计划不存在`；
  2. `盘点计划状态不允许开始`；
  3. `盘点范围内无库存`；
  4. `盘点明细生成失败`；
  5. `盘点计划开始失败`。

#### 8.2.5 取消盘点计划

- HTTP 方法：PUT
- 完整路径：`/wms/inventory-plan/{planNo}/cancel`
- 权限标识：`wms:inventory:edit`
- 建议角色：盘点主管
- 路径参数：`planNo`
- 处理流程：
  1. `IWmsInventoryPlanService.cancelPlan(planNo)`：锁计划 → 状态须为 1 或 2 → 存在状态 3（已调整）的明细即拒绝 → `updatePlanStatus(planNo, 当前状态, 4)`；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `盘点计划不存在`；
  2. `盘点计划状态不允许取消`；
  3. `已有明细调整库存，不能取消盘点计划`；
  4. `盘点计划取消失败`。

#### 8.2.6 提交盘点明细（实盘数）

- HTTP 方法：PUT
- 完整路径：`/wms/inventory-plan/{planNo}/details/{detailId}/submit`
- 权限标识：`wms:inventory:execute`
- 建议角色：盘点员
- 路径参数：`planNo`、`detailId`；请求体：`WmsInventorySubmitRequest`（`actualQty` 必填且 ≥ 0；`reason` 有差异时必填）
- 处理流程：
  1. 参数校验；
  2. `IWmsInventoryPlanService.submitDetail(planNo, detailId, request, username)`：实盘数空或负即拒绝 → 锁计划 → 状态须为 2 → 锁明细，须存在且属于该计划 → 状态须为 1 → `actualQty ≠ bookQty` 且原因为空即拒绝 → `submitDetail`（写 `actual_qty`、`reason`、`inventory_user`、`inventory_time`，状态 1 → 2）；
  3. 返回 `AjaxResult.success()`。
- 按序异常：
  1. 参数校验失败；
  2. `实盘数量不能小于0`；
  3. `盘点计划不存在`；
  4. `盘点计划不在盘点中`；
  5. `盘点明细不存在`；
  6. `盘点明细不属于该盘点计划`；
  7. `盘点明细已盘点`；
  8. `实盘与账面不一致时必须填写差异原因`；
  9. `盘点明细提交失败`。

#### 8.2.7 调整盘点差异

- HTTP 方法：PUT
- 完整路径：`/wms/inventory-plan/{planNo}/details/{detailId}/adjust`
- 权限标识：`wms:inventory:adjust`
- 建议角色：盘点主管
- 路径参数：`planNo`、`detailId`
- 处理流程：
  1. `IWmsInventoryPlanService.adjustDetail(planNo, detailId, username)`：锁计划 → 状态须为 2 → 锁明细，须存在、属于该计划、状态为 2 → `actualQty` 为空即拒绝 → 有差异时组装 `WmsStockAdjustCommand`（库位、SKU、批次、`bookQty`、`actualQty`、单号 = 计划单号）调 `IWmsStockService.adjust`：锁库存行 → `qty ≠ bookQty` 拒绝（并发变化）→ `lockedQty > actualQty` 拒绝 → `updateActualQty`（`qty = actual_qty`）→ 写类型 5（盘盈）/ 6（盘亏）流水 → `adjustDetail`（状态 2 → 3，写处理人与时间）；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `盘点计划不存在`；
  2. `盘点计划不在盘点中`；
  3. `盘点明细不存在`；
  4. `盘点明细不属于该盘点计划`；
  5. `仅已盘明细允许调整库存`；
  6. `实盘数量为空`；
  7. `盘点库存不存在`；
  8. `账面库存已发生变化，请重新盘点`；
  9. `实盘数量小于已锁定数量，请先释放出库预占`；
  10. `盘点库存调整失败`；
  11. `盘点明细调整失败`。

#### 8.2.8 完成盘点

- HTTP 方法：PUT
- 完整路径：`/wms/inventory-plan/{planNo}/finish`
- 权限标识：`wms:inventory:edit`
- 建议角色：盘点主管
- 路径参数：`planNo`
- 处理流程：
  1. `IWmsInventoryPlanService.finishPlan(planNo)`：锁计划 → 状态须为 2 → 存在状态 1 明细即拒绝 → `countDiffByPlanNo`（状态 2 且实盘 ≠ 账面）> 0 即拒绝 → `updateStatusByPlanNo(2 → 3)` 把零差异明细置已调整 → `finishPlan`（状态 2 → 3，写 `finish_time`）；
  2. 返回 `AjaxResult.success()`。
- 按序异常：
  1. `盘点计划不存在`；
  2. `盘点计划不在盘点中`；
  3. `存在未盘点明细，不能完成盘点`；
  4. `存在未调整库存的差异明细，不能完成盘点`；
  5. `盘点计划完成失败`。

### 8.3 wms_inventory_detail 盘点明细（无独立接口）

- 对应 Service：`IWmsInventoryPlanService.startPlan / getPlan / submitDetail / adjustDetail / finishPlan / cancelPlan`，明细随计划维护。
- 对应 Mapper：`WmsInventoryDetailMapper`（`batchInsertDetails`、`selectDetailsByPlanNo`、`selectDetailByIdForUpdate`、`countByPlanNoAndStatus`、`countDiffByPlanNo`、`submitDetail`、`adjustDetail`、`updateStatusByPlanNo`）。
- 业务规则：`book_qty` 在开始时固化；`diff_qty` 为生成列 `actual_qty - book_qty`；盲盘仅影响读取展示，不影响存储。

---

## 9. 已知缺口与建议（不在本次范围）

1. 出库单取消时未关闭已生成的复核任务、未重算波次状态，建议在 `cancel` 中补充 `check_task` 置取消与波次完成判断。
2. `batchManaged`（是否批次管理）目前无校验：非批次管理的 SKU 仍可携带批次号，建议在创建单据时校验。
3. `WmsAsnServiceImpl` 未校验仓库停用状态（仅校验存在），建议与退货/出库保持一致。
4. `WmsReturnServiceImpl` 未校验 `sourceOrder` 对应的出库单是否存在。
5. 仓库级数据权限未实现（见 1.2）。
6. 库位删除、SKU 删除未做引用校验，依赖数据库外键；建议改为停用并补校验。

