# WMS 入库、出库与库存 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在不向入库和出库暴露库存 Mapper 的前提下，实现采购入库、退货入库、出库全流程及库存查询，并保证状态流转与库存变更具备事务性和幂等性。

**Architecture:** Controller 接收经过校验的 DTO；各业务 Service 锁定主单或任务并执行状态流转；只有 `IWmsStockService` 操作库存和库存流水 Mapper。跨表动作使用 Spring `REQUIRED` 事务，库存使用行锁和数量条件更新。

**Tech Stack:** Java 17、Spring Boot 3.5.16、Spring Security、Spring MVC、MyBatis XML、MySQL、JUnit 5、Mockito、MockMvc。

**Spec:** `docs/wms-business-api-design.md`

## Global Constraints

- Java 遵循阿里开发手册，使用中文注释，业务接口和公共方法具有完整 Javadoc。
- 精细捕获业务异常，不捕获通用 `Exception`；业务失败使用 `ServiceException`。
- 入库和出库 Service 不得注入或调用 `WmsStockMapper`、`WmsStockLogMapper`。
- 不直接更新数据库生成列 `available_qty`、`diff_qty`。
- 出库状态固定为 1待分配、2已分配、3拣货中、4待复核、5已复核、6已发货、7已取消。
- 质检只允许 1退货、3报废，不允许 2让步接收。
- 库存分配采用整单全有或全无，缺货时保存 `shortage_flag = 1`。
- 不为移库、快照、盘点、复核差异自动处理增加实现。
- 不执行 Git commit、push 或清理用户现有变更。

---

## File Structure

### 库存核心

- `domain/WmsStock.java`、`WmsStockLog.java`：库存与流水模型。
- `domain/dto/WmsStockAllocateCommand.java`、`WmsStockAllocateItem.java`：整单分配输入。
- `domain/dto/WmsStockChangeCommand.java`：单条库存增加或扣减输入。
- `domain/dto/WmsStockAllocation.java`：库位级分配结果，同时用于释放和发运。
- `domain/dto/WmsStockShortage.java`：订单明细缺货结果。
- `domain/dto/WmsStockAllocationResult.java`：整单分配结果。
- `mapper/WmsStockMapper.java`、`WmsStockLogMapper.java` 及对应 XML：行锁、条件更新、插入和查询。
- `service/IWmsStockService.java`、`service/impl/WmsStockServiceImpl.java`：库存唯一业务入口。
- `controller/WmsStockController.java`：库存与流水只读接口。

### 入库

- 预约/收货：`WmsAsn`、`WmsAsnDetail`、`WmsReceive`、`WmsReceiveDetail`，对应 Mapper、XML、创建 DTO、Service、Controller。
- 质检：`WmsQcRecord`、`WmsQcSubmitRequest`、`WmsQcItemRequest`、`WmsQcResult`，对应 Mapper、XML、Service、Controller。
- 上架：`WmsPutawayTask`、`WmsPutawayCompleteRequest`、`WmsPutawayResult`，对应 Mapper、XML、Service、Controller。
- 退货：`WmsReturnIn`、`WmsReturnCreateRequest`、`WmsReturnItemRequest`、`WmsReturnInspectRequest`、`WmsReturnInspectResult`，对应 Mapper、XML、Service、Controller。
- `service/support/WmsNoGenerator.java`：统一生成不超过 32 字符的业务单号。

### 出库

- 订单：`WmsOutOrder`、`WmsOutOrderDetail`、订单创建 DTO、分配结果 DTO、Mapper、XML、Service、Controller。
- 波次：`WmsWave`、`WmsWaveCreateRequest`、Mapper、XML、Service、Controller。
- 拣货：`WmsPickTask`、`WmsPickCompleteRequest`、`WmsPickResult`、Mapper、XML、Service、Controller。
- 复核：`WmsCheckTask`、`WmsCheckSubmitRequest`、`WmsCheckResult`、Mapper、XML、Service、Controller。
- 发运：`WmsShip`、`WmsShipCreateRequest`、`WmsShipPackageRequest`、`WmsShipResult`、Mapper、XML、Service、Controller。

---

### Task 1: 库存核心与 SQL 约束

**Files:**
- Modify: `sql/wms.sql`
- Create: 本计划“库存核心”列出的全部文件。
- Test: `ruoyi-wms/src/test/java/com/ruoyi/wms/service/WmsStockServiceTest.java`、`ruoyi-admin/src/test/java/com/ruoyi/wms/WmsStockControllerTest.java`

**Interfaces:**
- Produces:
  - `WmsStockAllocationResult allocate(WmsStockAllocateCommand command)`
  - `void release(Long warehouseId, List<WmsStockAllocation> allocations)`
  - `WmsStock increase(WmsStockChangeCommand command)`
  - `void ship(Long warehouseId, String orderNo, List<WmsStockAllocation> allocations, String operator)`
  - `List<WmsStock> selectStockList(WmsStock query)`
  - `WmsStock selectStockById(Long id)`
  - `List<WmsStockLog> selectStockLogList(WmsStockLog query)`
- `WmsStockAllocateCommand` 包含 `Long warehouseId`、`String orderNo`、`List<WmsStockAllocateItem> items`。
- `WmsStockAllocateItem` 包含 `Long detailId`、`Long itemId`、`String batchNo`、`Integer qty`。
- `WmsStockChangeCommand` 包含 `warehouseId、locationCode、itemId、batchNo、qty、bizNo、operator`。
- `WmsStockAllocation` 包含 `detailId、itemId、batchNo、locationCode、qty`。

- [ ] **Step 1: 编写库存失败测试**

```java
@Test
void increaseAddsQtyAndWritesStockLog() {
    WmsStockChangeCommand command = new WmsStockChangeCommand();
    command.setWarehouseId(1L);
    command.setLocationCode("WH01-A-001");
    command.setItemId(2L);
    command.setBatchNo("");
    command.setQty(5);
    command.setBizNo("SJ001");
    command.setOperator("worker");
    WmsStock stock = new WmsStock();
    stock.setId(10L);
    stock.setQty(3);
    stock.setLockedQty(1);
    when(stockMapper.selectForUpdate(1L, "WH01-A-001", 2L, "")).thenReturn(stock);
    when(stockMapper.increaseQty(10L, 5)).thenReturn(1);

    WmsStock result = stockService.increase(command);

    assertEquals(8, result.getQty());
    verify(stockLogMapper).insertStockLog(argThat(log ->
            log.getChangeType() == 1 && log.getChangeQty() == 5
                    && log.getBeforeQty() == 3 && log.getAfterQty() == 8));
}
```

另写 `allocateReturnsShortagesWithoutUpdatingAnyStock`：两个明细中第二个可用量不足，断言 `result.getAllocations()` 为空、缺口的 `shortageQty` 正确，并调用 `verify(stockMapper, never()).increaseLockedQty(any(), any())`。另写 `shipRejectsInsufficientLockedQty`，断言抛出 `ServiceException("库存锁定数量不足")` 且不插入流水。

- [ ] **Step 2: 运行测试确认编译失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsStockServiceTest test`
Expected: FAIL，库存模型和 Service 尚不存在。

- [ ] **Step 3: 修改 SQL**

在 `wms_out_order.status` 后增加 `shortage_flag TINYINT NOT NULL DEFAULT 0 COMMENT '缺货标记 0正常 1缺货'`；状态注释改为七状态；`handle_type` 注释改为 `1退货 3报废`。保留现有库存 CHECK 和生成列。

- [ ] **Step 4: 实现 Mapper 与库存 Service**

Mapper 最小签名：

```java
WmsStock selectForUpdate(@Param("warehouseId") Long warehouseId,
        @Param("locationCode") String locationCode, @Param("itemId") Long itemId,
        @Param("batchNo") String batchNo);
List<WmsStock> selectAvailableForUpdate(@Param("warehouseId") Long warehouseId,
        @Param("itemId") Long itemId, @Param("batchNo") String batchNo);
int increaseQty(@Param("id") Long id, @Param("qty") Integer qty);
int increaseLockedQty(@Param("id") Long id, @Param("qty") Integer qty);
int decreaseLockedQty(@Param("id") Long id, @Param("qty") Integer qty);
int decreaseShippedQty(@Param("id") Long id, @Param("qty") Integer qty);
```

`increaseLockedQty` 的 WHERE 必须包含 `qty - locked_qty >= #{qty}`；`decreaseLockedQty` 包含 `locked_qty >= #{qty}`；`decreaseShippedQty` 包含 `qty >= #{qty} AND locked_qty >= #{qty}`。分配先锁行并汇总全部需求，确认充足后才逐条更新；任一条更新行数不为 1 都抛业务异常。空批次统一规范为空串。

- [ ] **Step 5: 实现只读 Controller**

提供 `GET /wms/stock/list`、`GET /wms/stock/{id}`、`GET /wms/stock/log/list`，权限分别为 `wms:stock:list`、`wms:stock:query`、`wms:stock:log`。

- [ ] **Step 6: 运行库存 Service 与 Controller 测试**

Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsStockServiceTest,WmsStockControllerTest test`
Expected: PASS，库存数量规则、流水和三个查询权限测试全部通过。

---

### Task 2: 到货预约与收货

**Files:**
- Create: `WmsAsn.java`、`WmsAsnDetail.java`、`WmsReceive.java`、`WmsReceiveDetail.java`。
- Create: `WmsAsnCreateRequest.java`、`WmsAsnDetailRequest.java`、`WmsReceiveCreateRequest.java`、`WmsReceiveDetailRequest.java`。
- Create: 四个领域对象对应的 Mapper、XML、`IWmsAsnService`、`IWmsReceiveService` 及实现、两个 Controller。
- Create: `service/support/WmsNoGenerator.java`。
- Test: `WmsAsnServiceTest.java`、`WmsReceiveServiceTest.java`、`WmsAsnControllerTest.java`、`WmsReceiveControllerTest.java`。

**Interfaces:**
- Produces: `String createAsn(WmsAsnCreateRequest request, String username)`。
- Produces: `String submitReceive(WmsReceiveCreateRequest request, String username)`。
- Produces: `WmsAsn getAsn(Long id)`、`List<WmsAsn> listAsn(WmsAsn query)`、`WmsReceive getReceive(Long id)`、`List<WmsReceive> listReceive(WmsReceive query)`。
- Produces: `int updateReceiveStatus(String receiveNo, Integer status)`，供质检和上架完成时更新收货单。

- [ ] **Step 1: 编写预约和收货失败测试**

```java
@Test
void submitReceiveRejectsIncompleteDetails() {
    WmsAsn asn = new WmsAsn();
    asn.setAsnNo("YY001");
    asn.setWarehouseId(1L);
    asn.setSupplierId(2L);
    asn.setStatus(1);
    when(asnMapper.selectByNoForUpdate("YY001")).thenReturn(asn);
    when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(List.of(detail(1L), detail(2L)));
    WmsReceiveCreateRequest request = new WmsReceiveCreateRequest();
    request.setAsnNo("YY001");
    request.setDetails(List.of(receiveItem(1L, 5)));

    ServiceException error = assertThrows(ServiceException.class,
            () -> receiveService.submitReceive(request, "receiver"));

    assertEquals("收货明细必须完整覆盖预约明细", error.getMessage());
    verify(receiveMapper, never()).insertReceive(any());
}
```

预约测试必须断言：空明细由 DTO 校验拒绝；正常创建生成 `YY` 前缀单号、状态 1 和创建人。收货测试覆盖预约不存在、状态非 1、明细重复、外单明细、负数数量、差异原因缺失和正常状态 1→2。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsAsnServiceTest,WmsReceiveServiceTest test`
Expected: FAIL，入库类型尚不存在。

- [ ] **Step 3: 实现单号生成器**

```java
public static String next(String prefix) {
    String date = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
    return (prefix + date + IdUtils.fastSimpleUUID().substring(0, 10)).toUpperCase(Locale.ROOT);
}
```

生成器仅负责单号；Mapper 插入遇到唯一键冲突由全局数据库异常处理，不捕获通用异常。

- [ ] **Step 4: 实现预约创建与查询**

Controller 使用 `@Validated @RequestBody`；DTO 对明细使用 `@NotEmpty`、`@Valid`，数量使用 `@Min(1)`。Service 校验仓库、供应商和 SKU 存在，主单和明细在同一事务写入。

- [ ] **Step 5: 实现整单收货**

使用 `selectByNoForUpdate` 锁预约单；将请求明细转为按 `asnDetailId` 唯一索引的 Map，键数量与预约明细数量一致且覆盖全部 ID 才允许提交。复制预约的 SKU、批次、预计数量到收货明细，保存实收数量和差异原因，信任数据库计算 `diff_qty`。

- [ ] **Step 6: 实现接口并验证**

实现文档 6.1、6.2 的六个接口及权限测试。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsAsnServiceTest,WmsReceiveServiceTest,WmsAsnControllerTest,WmsReceiveControllerTest test`
Expected: PASS。

---

### Task 3: 质检与上架任务生成

**Files:**
- Create: `WmsQcRecord.java`、`WmsPutawayTask.java` 及 Mapper、XML。
- Create: `WmsQcSubmitRequest.java`、`WmsQcItemRequest.java`、`WmsQcResult.java`。
- Create: `IWmsQcService.java`、`WmsQcServiceImpl.java`、`WmsQcController.java`。
- Test: `WmsQcServiceTest.java`、`WmsQcControllerTest.java`。

**Interfaces:**
- Consumes: `WmsReceiveMapper.selectByNoForUpdate`、`WmsReceiveDetailMapper.selectByReceiveNo`。
- Produces: `WmsQcResult submitQc(WmsQcSubmitRequest request, String username)`；结果包含 `List<String> qcNos`、`List<String> taskNos`。
- Produces 给后续任务：`WmsPutawayTaskMapper.insertTask(WmsPutawayTask task)`、`countUnfinishedBySource(sourceType, sourceNo)`。

- [ ] **Step 1: 编写质检失败测试**

```java
@Test
void submitQcRejectsConcessionHandling() {
    WmsReceive receive = receive(1, 1L);
    WmsReceiveDetail detail = receiveDetail(10L, 2L, "B1", 5);
    when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive);
    when(receiveDetailMapper.selectByReceiveNo("SH001")).thenReturn(List.of(detail));
    WmsQcSubmitRequest request = qcRequest("SH001", 10L, 3, 2, 2);

    ServiceException error = assertThrows(ServiceException.class,
            () -> qcService.submitQc(request, "qc-user"));

    assertEquals("不合格处理方式只能为退货或报废", error.getMessage());
    verify(putawayTaskMapper, never()).insertTask(any());
}
```

另写数量之和不等于实收数、明细不完整、重复明细、非待质检、全合格生成任务、全不合格且报废时收货单直接完成六组测试。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsQcServiceTest test`
Expected: FAIL。

- [ ] **Step 3: 实现质检事务**

锁定收货单并校验状态 1；完整匹配收货明细；逐条生成 `QC` 单号和质检记录，`qc_qty` 取实收数。仅合格数量大于 0 时生成 `SJ` 任务，`source_type = 1`、`source_no = receiveNo`、状态 1。没有生成任务时将收货单更新为 3，否则更新为 2。

- [ ] **Step 4: 实现接口并验证**

实现文档 6.3 的三个接口。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsQcServiceTest,WmsQcControllerTest test`
Expected: PASS。

---

### Task 4: 上架执行与退货入库

**Files:**
- Create: 上架 DTO、Service、Controller；退货领域对象、DTO、Mapper、XML、Service、Controller。
- Modify: `WmsPutawayTaskMapper.java` 及 XML，增加行锁和状态更新。
- Test: `WmsPutawayServiceTest.java`、`WmsReturnServiceTest.java`、对应 Controller 测试。

**Interfaces:**
- Consumes: `IWmsStockService.increase(WmsStockChangeCommand command)`。
- Produces: `WmsPutawayResult claim(String taskNo, String username)`。
- Produces: `WmsPutawayResult complete(String taskNo, String actualLoc, String username)`。
- Produces: `List<String> createReturns(WmsReturnCreateRequest request, String username)`。
- Produces: `WmsReturnInspectResult inspect(String returnNo, WmsReturnInspectRequest request)`。

- [ ] **Step 1: 编写上架和退货失败测试**

```java
@Test
void completePutawayIncreasesStockBeforeCompletingSource() {
    WmsPutawayTask task = putawayTask(2, "worker", 1, "SH001");
    when(taskMapper.selectByNoForUpdate("SJ001")).thenReturn(task);
    when(locationMapper.selectEnabledByCode("WH01-A-001")).thenReturn(location(1L));
    when(taskMapper.complete("SJ001")).thenReturn(1);
    when(taskMapper.countUnfinishedBySource(1, "SH001")).thenReturn(0);

    WmsPutawayResult result = putawayService.complete("SJ001", "WH01-A-001", "worker");

    verify(stockService).increase(argThat(command -> command.getQty() == 5));
    verify(receiveMapper).updateReceiveStatus("SH001", 3);
    assertEquals(3, result.getSourceStatus());
}
```

补充非领取人、库位仓库不匹配、重复完成、库存异常时不完成主单测试。退货覆盖可再售生成来源类型 2 的任务、报损直接完成、非法等级和重复验货。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsPutawayServiceTest,WmsReturnServiceTest test`
Expected: FAIL。

- [ ] **Step 3: 实现上架事务**

领取仅允许状态 1，写入当前用户和状态 2。完成时锁任务，要求状态 2 且领取人匹配；校验库位存在、启用、仓库匹配；调用库存 Service 后更新任务状态 3、实际库位和完成时间。来源类型 1 在全部任务完成后完成收货单，来源类型 2 在全部任务完成后完成退货单。

- [ ] **Step 4: 实现退货事务**

创建时每个 SKU 生成独立 `TH` 单号并共用运单号。验货锁定退货单且要求状态 1；等级 1 创建待上架任务并更新状态 2，等级 2 直接更新状态 3。

- [ ] **Step 5: 实现接口并验证**

实现文档 6.4、6.5 的八个接口。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsPutawayServiceTest,WmsReturnServiceTest,WmsPutawayControllerTest,WmsReturnControllerTest test`
Expected: PASS。

---

### Task 5: 出库单、整单分配与取消

**Files:**
- Create: `WmsOutOrder.java`、`WmsOutOrderDetail.java`、`WmsPickTask.java` 对应 Mapper/XML；创建和分配 DTO；订单 Service、Controller。
- Test: `WmsOutOrderServiceTest.java`、`WmsOutOrderControllerTest.java`。

**Interfaces:**
- Consumes: `IWmsStockService.allocate` 和 `release`。
- Produces: `String createOrder(WmsOutOrderCreateRequest request, String username)`。
- Produces: `WmsOutAllocateResult allocate(String orderNo)`，结果包含 `success`、任务号列表和缺货列表。
- Produces: `void cancel(String orderNo)`。

- [ ] **Step 1: 编写出库失败测试**

```java
@Test
void allocateMarksWholeOrderShortWithoutCreatingTasks() {
    WmsOutOrder order = outOrder(1, 1L);
    when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order);
    when(outDetailMapper.selectByOrderNo("CK001")).thenReturn(List.of(outDetail(10L, 2L, null, 5)));
    WmsStockAllocationResult stockResult = new WmsStockAllocationResult();
    stockResult.setShortages(List.of(shortage(10L, 5, 2)));
    when(stockService.allocate(any())).thenReturn(stockResult);

    WmsOutAllocateResult result = outOrderService.allocate("CK001");

    assertFalse(result.getSuccess());
    verify(outOrderMapper).updateShortageFlag("CK001", 1);
    verify(pickTaskMapper, never()).insertTask(any());
    verify(outOrderMapper, never()).updateStatus("CK001", 2);
}
```

补充分配成功创建 `wave_no = null` 的任务、状态改 2、缺货标记清零；取消分别覆盖状态 1 无库存释放、状态 2～5 释放并取消未完成任务、状态 6/7 拒绝。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsOutOrderServiceTest test`
Expected: FAIL。

- [ ] **Step 3: 实现订单创建与整单分配**

创建校验仓库、SKU 和收件信息，明细数量大于 0。分配锁订单并要求状态 1，将明细转成库存命令；缺货只保存标记并返回；成功后将库存分配结果转换为 `JH` 任务，同一事务插入任务、更新订单状态和缺货标记。

- [ ] **Step 4: 实现发货前取消**

锁订单，状态 6 或 7 直接拒绝。查询订单全部分配任务，将尚未发运的锁定明细转成 `WmsStockAllocation` 并调用一次库存释放；将状态 1、2 的任务更新为 4，最后订单更新为 7。

- [ ] **Step 5: 实现接口并验证**

实现文档 7.1 的五个接口。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsOutOrderServiceTest,WmsOutOrderControllerTest test`
Expected: PASS。

---

### Task 6: 波次与拣货

**Files:**
- Create: `WmsWave.java`、`WmsCheckTask.java`、波次 DTO、Mapper/XML、Service、Controller；拣货 DTO、Service、Controller；复核 Mapper/XML。
- Modify: `WmsPickTaskMapper.java` 及 XML，增加波次回填、行锁、状态与实拣数量更新。
- Test: `WmsWaveServiceTest.java`、`WmsPickTaskServiceTest.java`、对应 Controller 测试。

**Interfaces:**
- Produces: `String createWave(WmsWaveCreateRequest request, String username)`。
- Produces: `WmsPickResult start(String taskNo, String username)`。
- Produces: `WmsPickResult complete(String taskNo, Integer pickedQty, String username)`。
- Produces 给发运：`WmsPickTaskMapper.selectByOrderNo(orderNo)`。

- [ ] **Step 1: 编写波次和拣货失败测试**

```java
@Test
void lastPickCompletionMovesOrderToPendingCheck() {
    WmsPickTask task = pickTask(2, "picker", "BC001", "CK001", 5);
    when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task);
    when(pickTaskMapper.complete("JH001", 5)).thenReturn(1);
    when(pickTaskMapper.countUnfinishedByOrder("CK001")).thenReturn(0);
    when(pickTaskMapper.countUnfinishedByWave("BC001")).thenReturn(0);
    when(outOrderMapper.updateStatus("CK001", 4)).thenReturn(1);

    WmsPickResult result = pickTaskService.complete("JH001", 5, "picker");

    verify(checkTaskMapper).insertTask(argThat(check -> check.getStatus() == 1
            && check.getCheckQty() == 5));
    assertEquals(4, result.getOrderStatus());
}
```

波次测试覆盖跨仓库、非已分配、任务已有波次和正常回填；拣货测试覆盖未加入波次、非当前拣货人、实拣不等、订单首次开始改 3、波次开始改 2。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsWaveServiceTest,WmsPickTaskServiceTest test`
Expected: FAIL。

- [ ] **Step 3: 实现波次和拣货事务**

波次创建逐单加锁并按订单号排序，验证同仓库和状态 2，只更新 `wave_no IS NULL` 的任务。开始拣货要求任务状态 1、wave_no 非空、订单状态 2 或 3；订单为 2 时改为 3，波次为 1 时改为 2。完成要求任务状态 2、用户匹配、实拣数等于应拣数；订单全部完成后生成 `FH` 复核任务并将订单改为 4。

- [ ] **Step 4: 实现接口并验证**

实现文档 7.2、7.3 的七个接口。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsWaveServiceTest,WmsPickTaskServiceTest,WmsWaveControllerTest,WmsPickTaskControllerTest test`
Expected: PASS。

---

### Task 7: 复核与发运

**Files:**
- Create: `WmsShip.java`、复核/发运 DTO、发运 Mapper/XML、复核与发运 Service、Controller。
- Modify: `WmsCheckTaskMapper.java` 及 XML，增加行锁、按订单查询和复核提交更新。
- Test: `WmsCheckTaskServiceTest.java`、`WmsShipServiceTest.java`、对应 Controller 测试。

**Interfaces:**
- Produces: `WmsCheckResult submit(String checkNo, WmsCheckSubmitRequest request, String username)`。
- Produces: `WmsShipResult ship(WmsShipCreateRequest request, String username)`，Controller 传入当前登录用户。
- Consumes: `IWmsStockService.ship(warehouseId, orderNo, allocations, operator)`。

- [ ] **Step 1: 编写复核和发运失败测试**

```java
@Test
void shipDeductsActualPickedAllocations() {
    WmsOutOrder order = outOrder(5, 1L);
    when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order);
    when(checkTaskMapper.selectByOrderNo("CK001")).thenReturn(checkTask(2));
    when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(List.of(pickedTask(2L, "B1", "WH01-A-001", 5)));

    WmsShipResult result = shipService.ship(shipRequest("CK001", "SF123"), "shipper");

    verify(stockService).ship(eq(1L), eq("CK001"), argThat(items ->
            items.size() == 1 && items.get(0).getQty() == 5), any());
    verify(outOrderMapper).updateStatus("CK001", 6);
    assertEquals(1, result.getShipNos().size());
}
```

复核测试覆盖正常、异常、异常说明必填、重复复核；发运测试覆盖非状态 5、复核非正常、运单号重复、库存异常时不保存发运单和不更新订单。

- [ ] **Step 2: 运行测试确认失败**

Run: `mvn -pl ruoyi-wms -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsCheckTaskServiceTest,WmsShipServiceTest test`
Expected: FAIL。

- [ ] **Step 3: 实现复核与发运事务**

复核锁任务和订单，要求任务状态 1、订单状态 4。数量一致则任务 2、订单 5；不一致则任务 3、订单保持 4。发运锁订单并要求状态 5、复核状态 2；先校验所有运单号不存在，在同一事务保存一个或多个 `FY` 发运单，将已完成任务的实拣数量传给库存 Service，最后订单改为 6。

- [ ] **Step 4: 实现接口并验证**

实现文档 7.4、7.5 的六个接口。Run: `mvn -pl ruoyi-admin -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=WmsCheckTaskServiceTest,WmsShipServiceTest,WmsCheckTaskControllerTest,WmsShipControllerTest test`
Expected: PASS。

---

### Task 8: 全量验证与文档校准

**Files:**
- Modify: `docs/wms-business-api-design.md`。
- Test: 全部 WMS Service 和 Controller 测试。

**Interfaces:**
- Consumes: 前七项任务的所有公开 Service 和 Controller。
- Produces: 与实际代码一致的最终接口文档。

- [ ] **Step 1: 静态核对库存边界**

Run: `mvn -pl ruoyi-wms -am test-compile`
Expected: BUILD SUCCESS。

检查入库和出库 Service 的 import 与字段，确认不存在 `WmsStockMapper`、`WmsStockLogMapper`；确认只有库存 XML 更新 `wms_stock` 和插入 `wms_stock_log`。

- [ ] **Step 2: 运行 WMS 模块全量测试**

Run: `mvn -pl ruoyi-wms -am test`
Expected: BUILD SUCCESS，0 failures，0 errors。

- [ ] **Step 3: 运行 Admin 全量测试**

Run: `mvn -pl ruoyi-admin -am test`
Expected: BUILD SUCCESS，0 failures，0 errors。

- [ ] **Step 4: 校准接口文档**

逐项对照 Controller 的方法、路径、权限和 DTO 字段，对照 ServiceException 校准错误信息；删除文档中的计划性措辞，保留实际行为。若代码与已确认设计存在差异，停止验证并修正代码，不通过修改业务规则掩盖实现偏差。

- [ ] **Step 5: 检查最终变更**

Run: `git status --short`
Expected: 仅出现本计划文件、SQL、WMS 业务代码、测试和文档的新增或修改；用户原有变更保持存在且不被回滚。
