# WMS 业务与接口设计

## 1. 文档范围

本文覆盖五个基础资料模块，以及采购入库、退货入库、出库和库存业务。所有接口统一按照“RESTful 动作、资源路径、权限名称、接口输入、接口输出、关键错误”的顺序描述。

本期实现范围：

- 基础资料：仓库、库区、库位、商品 SKU、供应商，保留现有实现。
- 采购入库：到货预约、收货、质检、上架。
- 退货入库：退货签收、验货、可再售商品上架、报损。
- 出库：出库单、库存分配、波次、拣货、复核、发运、发货前取消。
- 库存：库存查询、库存流水查询，以及供入库和出库调用的内部库存变更能力。
- 不在本期范围：移库、库存快照、盘点、复核差异自动处理、不合格品退货出库。

## 2. 核心业务流程

### 2.1 采购入库

| 操作 | 新增或变化的单据 | 状态变化 | 库存变化 |
|---|---|---|---|
| 采购员新建预约 | 预约单、预约明细 | 预约单进入 1待收货 | 无 |
| 收货员提交收货 | 收货单、收货明细 | 收货单进入 1待质检；预约单 1→2已收货 | 无 |
| 质检员提交质检 | 质检记录、合格品上架任务 | 收货单 1→2已质检；上架任务进入 1待上架 | 无 |
| 作业员领取任务 | 上架任务 | 上架任务 1→2上架中，记录领取人 | 无 |
| 作业员确认库位 | 上架任务、库存、库存流水 | 上架任务 2→3已上架；全部任务完成后收货单 2→3已完成 | 增加 qty，available_qty 自动增加，写上入库流水 |

收货单只使用 `1待质检、2已质检、3已完成`，不设置待收货、已收货或部分收货状态。创建收货单即代表收货动作已经提交，少收或多收由明细的数据库生成列 `diff_qty = received_qty - expect_qty` 表示。

质检遵循以下规则：

- 一次提交整张收货单的全部质检明细，每个收货明细必须且只能出现一次。
- 每项满足 `qualified_qty + unqualified_qty = received_qty`，送检数量等于实收数量。
- 合格数量生成上架任务；合格数量为 0 时不生成任务。
- 不合格数量大于 0 时，处理方式必须填写，且只允许 `1退货、3报废`。
- 删除原设计中的 `2让步接收`，退货和报废均不增加库存。
- 没有上架任务的收货单在质检提交后直接完成；有任务的收货单等待全部任务上架后完成。

### 2.2 退货入库

| 操作 | 新增或变化的单据 | 状态变化 | 库存变化 |
|---|---|---|---|
| 签收退货包裹并录入 SKU | 每个 SKU 一条退货单 | 退货单进入 1待验货 | 无 |
| 验货为可再售 | 退货单、上架任务 | 退货单 1→2已验货；上架任务进入 1待上架 | 无 |
| 可再售商品完成上架 | 上架任务、退货单、库存、库存流水 | 上架任务 2→3已上架；退货单 2→3已完成 | 增加 qty，写上入库流水 |
| 验货为报损 | 退货单 | 退货单 1→3已完成 | 无 |

同一包裹的多条退货单共用 `tracking_no`，但每条退货单有独立 `return_no`、SKU、数量和验货结果。

### 2.3 出库

出库单使用七个状态：

| 值 | 状态 | 进入条件 |
|---|---|---|
| 1 | 待分配 | 创建订单，或整单分配缺货 |
| 2 | 已分配 | 整单库存分配成功 |
| 3 | 拣货中 | 订单下任一任务开始拣货 |
| 4 | 待复核 | 订单下全部拣货任务完成 |
| 5 | 已复核 | 复核数量一致且复核任务正常完成 |
| 6 | 已发货 | 发运保存和库存扣减成功 |
| 7 | 已取消 | 发货前取消成功 |

| 操作 | 新增或变化的单据 | 状态变化 | 库存变化 |
|---|---|---|---|
| 创建出库单 | 出库单、出库明细 | 出库单进入 1待分配 | 无 |
| 分配库存 | 拣货任务兼分配记录 | 成功后 1→2已分配；缺货保持 1 | 成功时 locked_qty 增加，available_qty 自动减少，qty 不变 |
| 生成波次 | 波次，回填拣货任务 wave_no | 波次进入 1待拣货 | 无 |
| 开始拣货 | 拣货任务、出库单、波次 | 任务 1→2拣货中；订单 2→3拣货中；波次 1→2拣货中 | 无 |
| 确认拣完 | 拣货任务、出库单、波次、复核任务 | 任务→3已完成；订单全部完成后→4待复核；复核任务进入 1待复核 | 无 |
| 提交复核 | 复核任务、出库单 | 正常：任务 1→2已复核，订单 4→5已复核；异常：任务→3异常，订单保持 4 | 无 |
| 提交发运 | 发运单、库存、库存流水、出库单 | 出库单 5→6已发货 | qty、locked_qty 同时减少，available_qty 不变，写发货流水 |
| 发货前取消 | 出库单、未完成拣货任务 | 出库单→7已取消；未完成任务→4已取消 | 释放 locked_qty，available_qty 自动恢复，qty 不变 |

分配规则：

- 复用 `wms_pick_task` 保存库存分配明细，分配时 `wave_no` 为空；生成波次只回填 `wave_no`，不重复创建任务。
- 整单全有或全无。任一明细不足时不锁定任何库存、不创建任何任务，并将订单 `shortage_flag` 设为 1。
- 缺货响应返回每个不足明细的 SKU、指定批次、需求数量、可用数量和缺口数量。
- 库存补齐后可重新分配；成功后 `shortage_flag` 清零。
- 只分配 `stock_status = 1` 且 `available_qty > 0` 的库存；指定批次时只使用对应批次，未指定时按库存 ID 顺序分配。
- 本期正常拣货流程要求实拣数量等于应拣数量，短拣不作为正常完成处理。

复核差异只记录并阻断发货，不自动修改库存。异常订单可取消并释放预占；差异修正流程不属于本期范围。

### 2.4 库存变更原则

- 上架：只增加 `qty`，写 `change_type = 1` 的流水。
- 分配：只增加 `locked_qty`，不写数量流水。
- 取消释放：只减少 `locked_qty`，不写数量流水。
- 发货：同时减少 `qty` 和 `locked_qty`，写 `change_type = 2` 的流水。
- `available_qty` 是数据库生成列，任何业务代码都不得直接更新。
- 始终满足 `qty >= 0`、`locked_qty >= 0`、`locked_qty <= qty`。

## 3. 服务边界与事务设计

### 3.1 服务职责

- 入库 Service 负责预约、收货、质检、退货和上架状态，不直接访问库存 Mapper。
- 出库 Service 负责订单、分配任务、波次、拣货、复核、发运和取消状态，不直接访问库存 Mapper。
- 库存 Service 是唯一操作 `WmsStockMapper`、`WmsStockLogMapper` 的业务层。
- Controller 只负责参数接收、当前用户获取和统一响应，不编写状态流转或库存计算。

库存 Service 内部能力：

| 方法能力 | 输入 | 输出 | 事务行为 |
|---|---|---|---|
| 整单预占 | 仓库、订单号、订单 SKU/批次/数量明细 | 分配明细或缺货明细 | 加入调用方事务；不足时不更新库存 |
| 释放预占 | 仓库、原分配库位/SKU/批次/数量 | 无 | 加入调用方事务，校验锁定量充足 |
| 上架增加 | 仓库、库位、SKU、批次、数量、业务单号、操作人 | 变更后的库存 | 加入调用方事务，新增或更新库存并写流水 |
| 发运扣减 | 仓库、订单号、实际拣货明细、操作人 | 无 | 加入调用方事务，校验库存和锁定量并写流水 |
| 库存查询 | 仓库、库位、SKU、批次、状态、分页 | 库存分页或详情 | 只读 |
| 流水查询 | 仓库、库位、SKU、批次、类型、业务单号、分页 | 流水分页 | 只读 |

### 3.2 并发与幂等

- 预约收货、收货质检、上架领取/完成、订单分配/取消、拣货开始/完成、复核、发运均先锁定主单或任务并校验状态。
- 库存分配按订单明细顺序及库存主键顺序加行锁，降低死锁概率。
- 库存更新同时携带数量条件，防止超锁、超扣和锁定量变成负数。
- 重复收货、重复质检、重复领取、重复上架、重复复核和重复发运均作为业务错误拒绝。
- 上架和发运的“库存变更、流水写入、任务或订单状态更新”处于同一事务，任一步失败全部回滚。
- 缺货分配是例外：不抛异常回滚缺货标记，而是保存 `shortage_flag = 1` 后返回缺货结果。

## 4. 统一接口约定

- 所有接口要求登录认证，并校验对应权限。
- 分页 Query 参数：`pageNum` 默认 1、`pageSize` 默认 10、`reasonable` 可选。
- 分页响应：`{ code: 200, msg: "查询成功", rows: [], total: 0 }`。
- 详情响应：`{ code: 200, msg: "操作成功", data: {} }`。
- 新业务的创建或动作接口在 `data` 中返回业务单号、任务号或处理结果，便于调用方继续流程。
- 业务异常、参数校验异常通常返回响应体 `code = 500`；认证失败为 401；权限不足为 403。
- 主单不存在、当前状态不允许操作、数量不一致、重复提交均返回明确中文错误信息。
- 时间格式为 `yyyy-MM-dd HH:mm:ss`，日期格式为 `yyyy-MM-dd`。
- 所有删除仍沿用现有逻辑删除方式；新业务主流程不提供物理删除接口。

## 5. 基础资料接口

### 5.1 字段模型

- Warehouse：`id、warehouseCode、warehouseName、address、manager、phone、status、remark、createBy、createTime、updateBy、updateTime`。
- Zone：`id、zoneCode、zoneName、warehouseId、zoneType、status、createTime、updateTime`。
- Location：`id、locationCode、warehouseId、zoneId、maxVolume、maxWeight、occupiedFlag、status、createTime、updateTime`。
- Item：`id、itemCode、itemName、styleCode、color、size、barcode、batchManaged、status、createTime、updateTime`。
- Supplier：`id、supplierCode、supplierName、contact、phone、address、status、createTime、updateTime`。
- `status`：1启用、0停用；`zoneType`：1存储、2拣选、3暂存、4退货；`occupiedFlag`：0空闲、1占用，只读；`batchManaged`：0否、1是。

### 5.2 仓库

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/warehouse/list` | `wms:warehouse:list` | 编码、名称、负责人、电话模糊查询，状态精确查询，分页参数 | Warehouse 分页 | 通用错误 |
| GET | `/wms/warehouse/tree` | `wms:warehouse:list` | 无 | 仓库→库区→库位三级树 | 通用错误 |
| GET | `/wms/warehouse/{id}` | `wms:warehouse:query` | Path：仓库 ID | Warehouse | ID 类型错误；不存在时无 data |
| POST | `/wms/warehouse` | `wms:warehouse:add` | 编码、名称必填；地址、负责人、电话、状态、备注可选 | 操作结果 | 字段校验；仓库编码重复 |
| PUT | `/wms/warehouse` | `wms:warehouse:edit` | ID 及可修改字段，编码和名称仍必填 | 操作结果 | 字段校验；编码重复；操作失败 |
| DELETE | `/wms/warehouse/{ids}` | `wms:warehouse:remove` | Path：逗号分隔 ID | 操作结果 | 仓库下存在库区不能删除；操作失败 |

### 5.3 库区

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/zone/list` | `wms:zone:list` | 仓库 ID、类型、状态精确查询，编码和名称模糊查询，分页参数 | Zone 分页 | 通用错误 |
| GET | `/wms/zone/{id}` | `wms:zone:query` | Path：库区 ID | Zone | ID 类型错误；不存在时无 data |
| POST | `/wms/zone` | `wms:zone:add` | 编码、名称、仓库 ID 必填；类型、状态可选 | 操作结果 | 字段校验；编码重复；所属仓库不存在 |
| PUT | `/wms/zone` | `wms:zone:edit` | ID 及可修改字段，编码、名称、仓库 ID 必填 | 操作结果 | 同新增；操作失败 |
| DELETE | `/wms/zone/{ids}` | `wms:zone:remove` | Path：逗号分隔 ID | 操作结果 | 库区下存在库位不能删除；操作失败 |

### 5.4 库位

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/location/list` | `wms:location:list` | 仓库、库区、占用标记、状态精确查询，编码模糊查询，分页参数 | Location 分页 | 通用错误 |
| GET | `/wms/location/{id}` | `wms:location:query` | Path：库位 ID | Location | ID 类型错误；不存在时无 data |
| POST | `/wms/location` | `wms:location:add` | 编码、仓库 ID、库区 ID 必填；体积、承重、状态可选 | 操作结果 | 字段校验；编码重复；库区不存在；仓库与库区不一致 |
| PUT | `/wms/location` | `wms:location:edit` | ID 及可修改字段，编码、仓库 ID、库区 ID 必填 | 操作结果 | 同新增；操作失败 |
| PUT | `/wms/location/{id}/status/{status}` | `wms:location:edit` | Path：ID、目标状态 0/1 | 操作结果 | 状态只能为 0 或 1；操作失败 |
| DELETE | `/wms/location/{ids}` | `wms:location:remove` | Path：逗号分隔 ID | 操作结果 | 操作失败 |

### 5.5 商品 SKU

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/item/list` | `wms:item:list` | SKU 编码、名称、款号模糊查询；颜色、尺码、条码、批次标记、状态精确查询；分页参数 | Item 分页 | 通用错误 |
| GET | `/wms/item/{id}` | `wms:item:query` | Path：SKU ID | Item | ID 类型错误；不存在时无 data |
| POST | `/wms/item` | `wms:item:add` | SKU 编码、名称、款号、颜色、尺码必填；条码、批次标记、状态可选 | 操作结果 | 字段校验；SKU 编码重复 |
| PUT | `/wms/item` | `wms:item:edit` | ID 及可修改字段，新增必填字段仍必填 | 操作结果 | 字段校验；编码重复；操作失败 |
| DELETE | `/wms/item/{ids}` | `wms:item:remove` | Path：逗号分隔 ID | 操作结果 | 操作失败 |

### 5.6 供应商

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/supplier/list` | `wms:supplier:list` | 编码、名称、联系人、电话模糊查询，状态精确查询，分页参数 | Supplier 分页 | 通用错误 |
| GET | `/wms/supplier/{id}` | `wms:supplier:query` | Path：供应商 ID | Supplier | ID 类型错误；不存在时无 data |
| POST | `/wms/supplier` | `wms:supplier:add` | 编码、名称必填；联系人、电话、地址、状态可选 | 操作结果 | 字段校验；供应商编码重复 |
| PUT | `/wms/supplier` | `wms:supplier:edit` | ID 及可修改字段，编码和名称仍必填 | 操作结果 | 字段校验；编码重复；操作失败 |
| DELETE | `/wms/supplier/{ids}` | `wms:supplier:remove` | Path：逗号分隔 ID | 操作结果 | 操作失败 |

基础资料字段长度沿用现有实体校验。编码唯一性检查包含已逻辑删除的数据，因此已删除记录的编码仍不能复用。

## 6. 入库接口

### 6.1 到货预约

预约创建 Body：`supplierId` 可选，`warehouseId` 必填，`expectArrive` 可选，`details` 至少一项；明细包含 `itemId、expectQty、batchNo`，其中预计数量必须大于 0。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/asn` | `wms:asn:add` | 上述预约创建 Body | `data.asnNo` | 仓库、供应商或 SKU 无效；明细为空；数量错误 |
| GET | `/wms/asn/list` | `wms:asn:list` | 预约单号、供应商 ID、仓库 ID、状态、分页参数 | 预约主单分页 | 通用错误 |
| GET | `/wms/asn/{id}` | `wms:asn:query` | Path：预约 ID | 预约主单及明细 | 预约单不存在 |

### 6.2 收货

收货提交 Body：`asnNo` 必填，`receiveTime` 可选，`details` 必须完整覆盖预约明细；每项包含 `asnDetailId、receivedQty、diffReason`，实收数量不能小于 0，存在差异时差异原因必填。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/receive` | `wms:receive:add` | 上述收货提交 Body | `data.receiveNo` | 预约不存在；预约已收货或取消；明细缺失、重复或不属于预约；数量错误 |
| GET | `/wms/receive/list` | `wms:receive:list` | 收货单号、预约单号、仓库 ID、状态、分页参数 | 收货主单分页 | 通用错误 |
| GET | `/wms/receive/{id}` | `wms:receive:query` | Path：收货 ID | 收货主单及明细，明细含 diff_qty | 收货单不存在 |

### 6.3 质检

质检提交 Body：`receiveNo` 必填，`records` 必须完整覆盖收货明细；每项包含 `receiveDetailId、qualifiedQty、unqualifiedQty、handleType`。处理方式是 1退货或3报废，仅在存在不合格数量时必填。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/qc` | `wms:qc:add` | 上述质检提交 Body | `data.qcNos`、`data.taskNos` | 收货单不存在或状态错误；明细不完整；质检数量不等于实收数量；处理方式错误；重复质检 |
| GET | `/wms/qc/list` | `wms:qc:list` | 质检单号、收货单号、SKU、分页参数 | 质检记录分页 | 通用错误 |
| GET | `/wms/qc/{id}` | `wms:qc:query` | Path：质检记录 ID | 质检记录 | 质检记录不存在 |

### 6.4 上架任务

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/putaway/list` | `wms:putaway:list` | 任务号、来源类型、来源单号、SKU、状态、领取人、分页参数 | 上架任务分页 | 通用错误 |
| GET | `/wms/putaway/{id}` | `wms:putaway:query` | Path：任务 ID | 上架任务详情 | 任务不存在 |
| PUT | `/wms/putaway/{taskNo}/claim` | `wms:putaway:edit` | Path：任务号，操作人取当前登录用户 | `data.taskNo`、`data.status`、`data.sourceType`、`data.sourceNo`、`data.sourceStatus` | 上架任务不存在；上架任务状态不允许领取 |
| PUT | `/wms/putaway/{taskNo}/complete` | `wms:putaway:edit` | Path：任务号；Body：`actualLoc` 必填 | `data.taskNo`、`data.status`、`data.sourceType`、`data.sourceNo`、`data.sourceStatus` | 上架任务不存在；上架任务状态不允许完成；只能由领取人完成上架；库位不存在或已停用；库位不属于来源仓库；来源单状态错误 |

### 6.5 退货入库

退货创建 Body：`trackingNo、warehouseId` 必填，`sourceOrder` 可选，`items` 至少一项；每项包含 `itemId、qty、batchNo、returnReason`，退货数量必须大于 0。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/return-in` | `wms:return:add` | 上述退货创建 Body | `data.returnNos` | 仓库不存在或已停用；SKU不存在或已停用；明细为空；数量错误 |
| GET | `/wms/return-in/list` | `wms:return:list` | 退货单号、运单号、仓库 ID、原出库单号、SKU、状态、分页参数 | 退货单分页 | 通用错误 |
| GET | `/wms/return-in/{id}` | `wms:return:query` | Path：退货 ID | 退货单详情 | 退货单不存在 |
| PUT | `/wms/return-in/{returnNo}/inspect` | `wms:return:edit` | Path：退货单号；Body：`grade` 为1可再售或2报损，`remark` 可选 | `data.returnNo`、`data.taskNo`（可再售时）、`data.status` | 退货单不存在；退货单状态不允许验货；验货等级只能为可再售或报损 |

## 7. 出库接口

### 7.1 出库单

出库创建 Body：`warehouseId、receiverName、receiverPhone、receiverAddress、details` 必填；`extOrderNo、priority、expectShipDate` 可选；明细包含 `itemId、orderQty、batchNo`，订单数量必须大于 0。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/out-order` | `wms:out:add` | 上述出库创建 Body | `data.orderNo` | 仓库或 SKU 无效；收件信息缺失；明细为空；数量错误 |
| GET | `/wms/out-order/list` | `wms:out:list` | 出库单号、平台订单号、仓库 ID、状态、缺货标记、分页参数 | 出库主单分页 | 通用错误 |
| GET | `/wms/out-order/{id}` | `wms:out:query` | Path：出库单 ID | 出库主单、明细、分配/拣货任务 | 出库单不存在 |
| POST | `/wms/out-order/{orderNo}/allocate` | `wms:out:edit` | Path：出库单号 | `data.success`、`data.orderNo`、`data.status`、`data.shortageFlag`、`data.tasks`、`data.shortages` | 出库单不存在；出库单状态不允许分配。整单缺货不抛异常，返回 `success=false`、`shortageFlag=1` 及缺货明细，订单保持 1 |
| PUT | `/wms/out-order/{orderNo}/cancel` | `wms:out:edit` | Path：出库单号 | `data.orderNo` | 出库单不存在；已发货订单不能取消；已取消订单不能重复取消；释放库存失败 |

### 7.2 波次

波次创建 Body：`warehouseId` 必填，`orderNos` 至少一个；所有订单必须属于该仓库、处于已分配状态且存在未分配波次的任务。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/wave` | `wms:wave:add` | 上述波次创建 Body | `data.waveNo` | 仓库不存在或已停用；出库单不存在；订单不属于所选仓库；订单状态不允许生成波次；订单没有可加入波次的拣货任务 |
| GET | `/wms/wave/list` | `wms:wave:list` | 波次号、仓库 ID、状态、分页参数 | 波次分页 | 通用错误 |
| GET | `/wms/wave/{id}` | `wms:wave:query` | Path：波次 ID | 波次及拣货任务 | 波次不存在 |

### 7.3 拣货任务

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/pick-task/list` | `wms:pick:list` | 任务号、波次号、订单号、SKU、状态、拣货人、分页参数 | 拣货任务分页 | 通用错误 |
| GET | `/wms/pick-task/{id}` | `wms:pick:query` | Path：任务 ID | 拣货任务详情 | 任务不存在 |
| PUT | `/wms/pick-task/{taskNo}/start` | `wms:pick:edit` | Path：任务号，拣货人取当前登录用户 | `data.taskNo`、`data.orderStatus` | 拣货任务不存在；拣货任务状态不允许开始；拣货任务未加入波次；订单状态不允许开始拣货 |
| PUT | `/wms/pick-task/{taskNo}/complete` | `wms:pick:edit` | Path：任务号；Body：`pickedQty`，必须等于应拣数量 | `data.taskNo`、订单状态、复核任务号 | 非拣货中；非当前拣货人；实拣数量不一致；重复完成 |

### 7.4 复核任务

复核提交 Body：`actualQty` 必填且不能小于 0，`remark` 可选；实际数量与应复核数量不一致时异常说明必填。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/check-task/list` | `wms:check:list` | 复核单号、订单号、状态、复核人、分页参数 | 复核任务分页 | 通用错误 |
| GET | `/wms/check-task/{id}` | `wms:check:query` | Path：复核任务 ID | 复核任务详情 | 复核任务不存在 |
| PUT | `/wms/check-task/{checkNo}/submit` | `wms:check:edit` | Path：复核单号；Body：上述复核提交内容 | `data.checkNo`、`data.status`、`data.orderStatus` | 复核任务不存在；复核任务状态不允许复核；订单非待复核；数量不一致时必须填写异常说明；复核提交失败 |

### 7.5 发运

发运创建 Body：`orderNo` 必填，`packages` 至少一项；包裹包含 `carrier、trackingNo、weight`，运单号必填且全局唯一，重量必须大于 0（如填写）。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| POST | `/wms/ship` | `wms:ship:add` | 上述发运创建 Body，可一次提交多个包裹 | `data.shipNos`、`data.shipTime` | 出库单不存在；订单已发运，请勿重复发运；订单已取消；复核异常，不能发货；订单非已复核；运单号重复；订单没有可发货的拣货任务；发运单保存失败 |
| GET | `/wms/ship/list` | `wms:ship:list` | 发运单号、订单号、快递公司、运单号、分页参数 | 发运单分页 | 通用错误 |
| GET | `/wms/ship/{id}` | `wms:ship:query` | Path：发运 ID | 发运单详情 | 发运单不存在 |

## 8. 库存查询接口

库存对象：`id、warehouseId、locationCode、itemId、batchNo、qty、lockedQty、availableQty、stockStatus、createTime、updateTime`。

流水对象：`id、warehouseId、locationCode、itemId、batchNo、changeType、changeQty、beforeQty、afterQty、bizNo、createBy、createTime`。

| RESTful 动作 | 资源路径 | 权限名称 | 接口输入 | 接口输出 | 关键错误 |
|---|---|---|---|---|---|
| GET | `/wms/stock/list` | `wms:stock:list` | 仓库 ID、库位编码、SKU ID、批次、库存状态、分页参数 | 库存分页 | 通用错误 |
| GET | `/wms/stock/{id}` | `wms:stock:query` | Path：库存 ID | 库存详情 | 库存不存在 |
| GET | `/wms/stock/log/list` | `wms:stock:log` | 仓库 ID、库位编码、SKU ID、批次、变更类型、业务单号、分页参数 | 库存流水分页 | 通用错误 |

库存不提供公开的新增、修改、删除或调整接口。上架、分配、释放和发运只能由对应业务 Service 调用库存 Service 完成。

## 9. 数据库调整

- `wms_out_order.status` 注释调整为七状态：1待分配、2已分配、3拣货中、4待复核、5已复核、6已发货、7已取消。
- `wms_out_order` 新增 `shortage_flag TINYINT NOT NULL DEFAULT 0`，0正常、1缺货。
- `wms_qc_record.handle_type` 注释调整为 1退货、3报废，不再允许 2让步接收。
- 复用现有库存唯一键、数量 CHECK 约束、库存可用量生成列和收货差异生成列。
- 不新增独立分配表，不修改基础资料表结构。

## 10. 关键错误汇总

### 10.1 通用错误

- 未认证：`code = 401`，提示认证失败。
- 无权限：`code = 403`，`没有权限，请联系管理员授权`。
- 参数校验失败：`code = 500`，返回第一个明确字段错误。
- 参数类型不匹配：`code = 500`，提示参数类型和实际输入值。
- 数据库异常：`code = 500`，`数据处理失败，请联系管理员`。
- 基础资料写操作影响行数为 0：`code = 500`，`操作失败`。
- 基础资料详情不存在：仍返回成功但没有 `data`，不按 404 处理。

### 10.2 状态与重复提交错误

- 当前单据状态不允许目标动作，例如已收货预约再次收货、已上架任务再次完成。
- 当前登录用户不是上架领取人或拣货人。
- 任务未加入波次、任务已属于其他波次、波次包含跨仓库订单。
- 已发货订单不能取消，已取消订单不能继续分配、拣货、复核或发运。

### 10.3 数量与库存错误

- 预计、订单、退货数量必须大于 0；实收、质检、实拣、实复核数量不能小于 0。
- 收货明细和质检明细必须完整且不能重复。
- 合格数与不合格数之和必须等于实收数。
- 正常拣货完成时实拣数必须等于应拣数。
- 分配不足时整单不变更库存，并返回缺货明细。
- 发运时库存总量或锁定量不足则整个发运事务回滚。
- 取消时锁定量不足则整个取消事务回滚，避免库存被部分释放。

## 11. 测试与验收

- Service 测试覆盖正常状态流转和全部关键非法状态。
- 入库测试覆盖收货差异、质检数量、退货/报废、让步接收拒绝、重复上架及主单完成条件。
- 出库测试覆盖整单分配成功、整单缺货、波次回填、开始拣货进入状态3、复核正常/异常、发运扣减、取消释放。
- 库存测试验证入库只增加 qty、分配只增加 locked_qty、释放只减少 locked_qty、发运同时减少 qty 和 locked_qty，并校验流水前后数量。
- 测试验证入库和出库 Service 不依赖库存 Mapper。
- Controller 测试覆盖权限字符串、参数校验和统一响应。
- 数据库层面验证行锁 SQL、条件更新、唯一键和 CHECK 约束；具备 MySQL 测试环境时执行重复提交及并发分配验证。
- 实现完成后逐项校准本文的接口路径、权限、字段和错误信息，使文档与实际代码一致。
