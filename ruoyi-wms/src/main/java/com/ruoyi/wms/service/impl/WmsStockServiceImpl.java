package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsStockLog;
import com.ruoyi.wms.domain.dto.WmsStockAdjustCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocateCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocateItem;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.domain.dto.WmsStockAllocationResult;
import com.ruoyi.wms.domain.dto.WmsStockChangeCommand;
import com.ruoyi.wms.domain.dto.WmsStockMoveCommand;
import com.ruoyi.wms.domain.dto.WmsStockShortage;
import com.ruoyi.wms.mapper.WmsStockLogMapper;
import com.ruoyi.wms.mapper.WmsStockMapper;
import com.ruoyi.wms.service.IWmsStockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存核心服务实现
 */
@Service
public class WmsStockServiceImpl implements IWmsStockService {
    /** 上架入库流水类型 */
    private static final int CHANGE_TYPE_INCREASE = 1;
    /** 发货出库流水类型 */
    private static final int CHANGE_TYPE_SHIP = 2;
    /** 移库转出流水类型 */
    private static final int CHANGE_TYPE_MOVE_OUT = 3;
    /** 移库转入流水类型 */
    private static final int CHANGE_TYPE_MOVE_IN = 4;
    /** 盘盈流水类型 */
    private static final int CHANGE_TYPE_PROFIT = 5;
    /** 盘亏流水类型 */
    private static final int CHANGE_TYPE_LOSS = 6;
    /** 正常库存状态 */
    private static final int STOCK_STATUS_NORMAL = 1;

    @Autowired
    private WmsStockMapper stockMapper;

    @Autowired
    private WmsStockLogMapper stockLogMapper;

    @Override
    @Transactional
    public WmsStockAllocationResult allocate(WmsStockAllocateCommand command) {
        validateAllocateCommand(command);

        // 按物料统一锁行，指定批次需求优先，所有需求共享每行库存的剩余量
        Map<Long, List<WmsStockAllocateItem>> demandMap = new LinkedHashMap<>();
        for (WmsStockAllocateItem item : command.getItems()) {
            demandMap.computeIfAbsent(item.getItemId(), ignored -> new ArrayList<>()).add(item);
        }

        List<LockPlan> lockPlans = new ArrayList<>();
        List<WmsStockShortage> shortages = new ArrayList<>();
        for (Map.Entry<Long, List<WmsStockAllocateItem>> entry : demandMap.entrySet()) {
            List<WmsStock> stocks = stockMapper.selectAvailableForUpdate(
                    command.getWarehouseId(), entry.getKey(), "");
            List<WmsStockAllocateItem> prioritizedItems = entry.getValue().stream()
                    .sorted(Comparator.comparingInt((WmsStockAllocateItem item) ->
                            normalizeBatch(item.getBatchNo()).isEmpty() ? 1 : 0))
                    .toList();
            planAllocations(prioritizedItems, stocks, lockPlans, shortages);
        }

        WmsStockAllocationResult result = new WmsStockAllocationResult();
        if (!shortages.isEmpty()) {
            result.setShortages(shortages);
            return result;
        }

        // 所有明细均完成可行性校验后再统一扣减可用库存
        for (LockPlan plan : lockPlans) {
            if (stockMapper.increaseLockedQty(plan.stockId(), plan.allocation().getQty()) != 1) {
                throw new ServiceException("库存分配失败");
            }
        }
        result.setAllocations(lockPlans.stream().map(LockPlan::allocation).toList());
        return result;
    }

    @Override
    @Transactional
    public void release(Long warehouseId, List<WmsStockAllocation> allocations) {
        validateWarehouseId(warehouseId);
        validateAllocations(allocations);
        for (WmsStockAllocation allocation : allocations) {
            validateAllocation(allocation);
            String batchNo = normalizeBatch(allocation.getBatchNo());
            WmsStock stock = stockMapper.selectForUpdate(warehouseId, allocation.getLocationCode(),
                    allocation.getItemId(), batchNo);
            checkLockedQty(stock, allocation.getQty());
            if (stockMapper.decreaseLockedQty(stock.getId(), allocation.getQty()) != 1) {
                throw new ServiceException("库存释放失败");
            }
            stock.setLockedQty(stock.getLockedQty() - allocation.getQty());
        }
    }

    @Override
    @Transactional
    public WmsStock increase(WmsStockChangeCommand command) {
        validateChangeCommand(command);
        String batchNo = normalizeBatch(command.getBatchNo());
        WmsStock stock = stockMapper.selectForUpdate(command.getWarehouseId(), command.getLocationCode(),
                command.getItemId(), batchNo);
        int beforeQty;
        if (stock == null) {
            beforeQty = 0;
            stock = new WmsStock();
            stock.setWarehouseId(command.getWarehouseId());
            stock.setLocationCode(command.getLocationCode());
            stock.setItemId(command.getItemId());
            stock.setBatchNo(batchNo);
            stock.setQty(command.getQty());
            stock.setLockedQty(0);
            stock.setStockStatus(STOCK_STATUS_NORMAL);
            if (stockMapper.insertStock(stock) != 1) {
                throw new ServiceException("库存新增失败");
            }
        } else {
            beforeQty = stock.getQty();
            if (stockMapper.increaseQty(stock.getId(), command.getQty()) != 1) {
                throw new ServiceException("库存更新失败");
            }
            stock.setQty(beforeQty + command.getQty());
        }

        WmsStockLog stockLog = buildStockLog(command.getWarehouseId(), command.getLocationCode(),
                command.getItemId(), batchNo, CHANGE_TYPE_INCREASE, command.getQty(), beforeQty,
                stock.getQty(), command.getBizNo(), command.getOperator());
        stockLogMapper.insertStockLog(stockLog);
        return stock;
    }

    @Override
    @Transactional
    public void ship(Long warehouseId, String orderNo, List<WmsStockAllocation> allocations, String operator) {
        validateWarehouseId(warehouseId);
        if (orderNo == null || orderNo.isBlank()) {
            throw new ServiceException("出库单号不能为空");
        }
        validateAllocations(allocations);
        for (WmsStockAllocation allocation : allocations) {
            validateAllocation(allocation);
            String batchNo = normalizeBatch(allocation.getBatchNo());
            WmsStock stock = stockMapper.selectForUpdate(warehouseId, allocation.getLocationCode(),
                    allocation.getItemId(), batchNo);
            checkLockedQty(stock, allocation.getQty());
            if (stockMapper.decreaseShippedQty(stock.getId(), allocation.getQty()) != 1) {
                throw new ServiceException("库存发运失败");
            }

            int beforeQty = stock.getQty();
            int afterQty = beforeQty - allocation.getQty();
            stock.setQty(afterQty);
            stock.setLockedQty(stock.getLockedQty() - allocation.getQty());
            WmsStockLog stockLog = buildStockLog(warehouseId, allocation.getLocationCode(),
                    allocation.getItemId(), batchNo, CHANGE_TYPE_SHIP, -allocation.getQty(), beforeQty,
                    afterQty, orderNo, operator);
            stockLogMapper.insertStockLog(stockLog);
        }
    }

    @Override
    @Transactional
    public void move(WmsStockMoveCommand command) {
        validateMoveCommand(command);
        String batchNo = normalizeBatch(command.getBatchNo());

        // 双向移库统一按库位编码加锁，避免相反方向移库形成循环等待
        String firstLocation = command.getFromLocation().compareTo(command.getToLocation()) < 0
                ? command.getFromLocation() : command.getToLocation();
        String secondLocation = firstLocation.equals(command.getFromLocation())
                ? command.getToLocation() : command.getFromLocation();
        WmsStock first = stockMapper.selectForUpdate(command.getWarehouseId(), firstLocation,
                command.getItemId(), batchNo);
        WmsStock second = stockMapper.selectForUpdate(command.getWarehouseId(), secondLocation,
                command.getItemId(), batchNo);
        WmsStock source = firstLocation.equals(command.getFromLocation()) ? first : second;
        WmsStock target = firstLocation.equals(command.getToLocation()) ? first : second;

        if (source == null) {
            throw new ServiceException("原库位库存不存在");
        }
        if (!Integer.valueOf(STOCK_STATUS_NORMAL).equals(source.getStockStatus())) {
            throw new ServiceException("原库位库存已冻结");
        }
        if (target != null && !Integer.valueOf(STOCK_STATUS_NORMAL).equals(target.getStockStatus())) {
            throw new ServiceException("目标库位库存已冻结");
        }
        if (source.getQty() - source.getLockedQty() < command.getQty()) {
            throw new ServiceException("原库位可用库存不足");
        }
        if (stockMapper.decreaseMoveQty(source.getId(), command.getQty()) != 1) {
            throw new ServiceException("原库位库存扣减失败");
        }

        int sourceBeforeQty = source.getQty();
        source.setQty(sourceBeforeQty - command.getQty());
        int targetBeforeQty = target == null ? 0 : target.getQty();
        if (target == null) {
            target = new WmsStock();
            target.setWarehouseId(command.getWarehouseId());
            target.setLocationCode(command.getToLocation());
            target.setItemId(command.getItemId());
            target.setBatchNo(batchNo);
            target.setQty(command.getQty());
            target.setLockedQty(0);
            target.setStockStatus(STOCK_STATUS_NORMAL);
            if (stockMapper.insertStock(target) != 1) {
                throw new ServiceException("目标库位库存新增失败");
            }
        } else {
            if (stockMapper.increaseQty(target.getId(), command.getQty()) != 1) {
                throw new ServiceException("目标库位库存更新失败");
            }
            target.setQty(targetBeforeQty + command.getQty());
        }

        stockLogMapper.insertStockLog(buildStockLog(command.getWarehouseId(), command.getFromLocation(),
                command.getItemId(), batchNo, CHANGE_TYPE_MOVE_OUT, -command.getQty(), sourceBeforeQty,
                source.getQty(), command.getBizNo(), command.getOperator()));
        stockLogMapper.insertStockLog(buildStockLog(command.getWarehouseId(), command.getToLocation(),
                command.getItemId(), batchNo, CHANGE_TYPE_MOVE_IN, command.getQty(), targetBeforeQty,
                target.getQty(), command.getBizNo(), command.getOperator()));
    }

    @Override
    @Transactional
    public void adjust(WmsStockAdjustCommand command) {
        validateAdjustCommand(command);
        String batchNo = normalizeBatch(command.getBatchNo());
        WmsStock stock = stockMapper.selectForUpdate(command.getWarehouseId(), command.getLocationCode(),
                command.getItemId(), batchNo);
        if (stock == null) {
            throw new ServiceException("盘点库存不存在");
        }
        if (!stock.getQty().equals(command.getBookQty())) {
            throw new ServiceException("账面库存已发生变化，请重新盘点");
        }
        if (stock.getLockedQty() > command.getActualQty()) {
            throw new ServiceException("实盘数量小于已锁定数量，请先释放出库预占");
        }
        int diffQty = command.getActualQty() - command.getBookQty();
        if (diffQty == 0) {
            return;
        }
        if (stockMapper.updateActualQty(stock.getId(), command.getBookQty(), command.getActualQty()) != 1) {
            throw new ServiceException("盘点库存调整失败");
        }

        int changeType = diffQty > 0 ? CHANGE_TYPE_PROFIT : CHANGE_TYPE_LOSS;
        stockLogMapper.insertStockLog(buildStockLog(command.getWarehouseId(), command.getLocationCode(),
                command.getItemId(), batchNo, changeType, diffQty, command.getBookQty(),
                command.getActualQty(), command.getBizNo(), command.getOperator()));
        stock.setQty(command.getActualQty());
    }

    @Override
    public List<WmsStock> selectStockList(WmsStock query) {
        return stockMapper.selectStockList(query);
    }

    @Override
    public WmsStock selectStockById(Long id) {
        return stockMapper.selectStockById(id);
    }

    @Override
    public List<WmsStockLog> selectStockLogList(WmsStockLog query) {
        return stockLogMapper.selectStockLogList(query);
    }

    /** 按库存锁定顺序规划分配，指定批次仅使用匹配库存，缺货时不执行任何更新 */
    private void planAllocations(List<WmsStockAllocateItem> items, List<WmsStock> stocks,
            List<LockPlan> lockPlans, List<WmsStockShortage> shortages) {
        List<WmsStock> availableStocks = stocks == null ? List.of() : stocks;
        List<Integer> remainingQty = availableStocks.stream()
                .map(stock -> stock.getQty() - stock.getLockedQty())
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        for (WmsStockAllocateItem item : items) {
            String demandedBatch = normalizeBatch(item.getBatchNo());
            int unmetQty = item.getQty();
            for (int stockIndex = 0; stockIndex < availableStocks.size() && unmetQty > 0; stockIndex++) {
                WmsStock stock = availableStocks.get(stockIndex);
                if (!demandedBatch.isEmpty()
                        && !demandedBatch.equals(normalizeBatch(stock.getBatchNo()))) {
                    continue;
                }
                int availableQty = remainingQty.get(stockIndex);
                if (availableQty == 0) {
                    continue;
                }
                int allocatedQty = Math.min(unmetQty, availableQty);
                WmsStockAllocation allocation = new WmsStockAllocation();
                allocation.setDetailId(item.getDetailId());
                allocation.setItemId(item.getItemId());
                allocation.setBatchNo(normalizeBatch(stock.getBatchNo()));
                allocation.setLocationCode(stock.getLocationCode());
                allocation.setQty(allocatedQty);
                lockPlans.add(new LockPlan(stock.getId(), allocation));

                unmetQty -= allocatedQty;
                remainingQty.set(stockIndex, availableQty - allocatedQty);
            }
            if (unmetQty > 0) {
                WmsStockShortage shortage = new WmsStockShortage();
                shortage.setDetailId(item.getDetailId());
                shortage.setItemId(item.getItemId());
                shortage.setBatchNo(demandedBatch);
                shortage.setRequiredQty(item.getQty());
                shortage.setAvailableQty(item.getQty() - unmetQty);
                shortage.setShortageQty(unmetQty);
                shortages.add(shortage);
            }
        }
    }

    private void validateAllocateCommand(WmsStockAllocateCommand command) {
        if (command == null) {
            throw new ServiceException("库存分配命令不能为空");
        }
        validateWarehouseId(command.getWarehouseId());
        if (command.getItems() == null || command.getItems().isEmpty()) {
            throw new ServiceException("库存分配明细不能为空");
        }
        for (WmsStockAllocateItem item : command.getItems()) {
            if (item == null || item.getItemId() == null) {
                throw new ServiceException("分配物料不能为空");
            }
            validatePositiveQty(item.getQty());
        }
    }

    private void validateChangeCommand(WmsStockChangeCommand command) {
        if (command == null) {
            throw new ServiceException("库存变更命令不能为空");
        }
        validateWarehouseId(command.getWarehouseId());
        if (command.getLocationCode() == null || command.getLocationCode().isBlank()) {
            throw new ServiceException("库位编码不能为空");
        }
        if (command.getItemId() == null) {
            throw new ServiceException("物料ID不能为空");
        }
        if (command.getBizNo() == null || command.getBizNo().isBlank()) {
            throw new ServiceException("业务单号不能为空");
        }
        validatePositiveQty(command.getQty());
    }

    /** 校验移库命令的库存维度、业务单号和数量 */
    private void validateMoveCommand(WmsStockMoveCommand command) {
        if (command == null) {
            throw new ServiceException("移库命令不能为空");
        }
        validateWarehouseId(command.getWarehouseId());
        if (command.getItemId() == null) {
            throw new ServiceException("物料ID不能为空");
        }
        if (command.getFromLocation() == null || command.getFromLocation().isBlank()
                || command.getToLocation() == null || command.getToLocation().isBlank()) {
            throw new ServiceException("原库位和目标库位不能为空");
        }
        if (command.getFromLocation().equals(command.getToLocation())) {
            throw new ServiceException("原库位和目标库位不能相同");
        }
        if (command.getBizNo() == null || command.getBizNo().isBlank()) {
            throw new ServiceException("移库单号不能为空");
        }
        validatePositiveQty(command.getQty());
    }

    /** 校验盘点调整命令及账实数量 */
    private void validateAdjustCommand(WmsStockAdjustCommand command) {
        if (command == null) {
            throw new ServiceException("盘点调整命令不能为空");
        }
        validateWarehouseId(command.getWarehouseId());
        if (command.getLocationCode() == null || command.getLocationCode().isBlank()) {
            throw new ServiceException("库位编码不能为空");
        }
        if (command.getItemId() == null) {
            throw new ServiceException("物料ID不能为空");
        }
        if (command.getBookQty() == null || command.getBookQty() < 0
                || command.getActualQty() == null || command.getActualQty() < 0) {
            throw new ServiceException("账面数量和实盘数量不能小于0");
        }
        if (command.getBizNo() == null || command.getBizNo().isBlank()) {
            throw new ServiceException("盘点单号不能为空");
        }
    }

    private void validateAllocations(List<WmsStockAllocation> allocations) {
        if (allocations == null || allocations.isEmpty()) {
            throw new ServiceException("库存分配明细不能为空");
        }
    }

    private void validateAllocation(WmsStockAllocation allocation) {
        if (allocation == null || allocation.getItemId() == null) {
            throw new ServiceException("分配物料不能为空");
        }
        if (allocation.getLocationCode() == null || allocation.getLocationCode().isBlank()) {
            throw new ServiceException("库位编码不能为空");
        }
        validatePositiveQty(allocation.getQty());
    }

    private void validateWarehouseId(Long warehouseId) {
        if (warehouseId == null) {
            throw new ServiceException("仓库ID不能为空");
        }
    }

    private void validatePositiveQty(Integer qty) {
        if (qty == null || qty <= 0) {
            throw new ServiceException("库存数量必须大于0");
        }
    }

    private void checkLockedQty(WmsStock stock, Integer qty) {
        if (stock == null || stock.getLockedQty() < qty) {
            throw new ServiceException("库存锁定数量不足");
        }
    }

    private String normalizeBatch(String batchNo) {
        return batchNo == null ? "" : batchNo;
    }

    private WmsStockLog buildStockLog(Long warehouseId, String locationCode, Long itemId, String batchNo,
            int changeType, int changeQty, int beforeQty, int afterQty, String bizNo, String operator) {
        WmsStockLog stockLog = new WmsStockLog();
        stockLog.setWarehouseId(warehouseId);
        stockLog.setLocationCode(locationCode);
        stockLog.setItemId(itemId);
        stockLog.setBatchNo(batchNo);
        stockLog.setChangeType(changeType);
        stockLog.setChangeQty(changeQty);
        stockLog.setBeforeQty(beforeQty);
        stockLog.setAfterQty(afterQty);
        stockLog.setBizNo(bizNo);
        stockLog.setCreateBy(operator);
        return stockLog;
    }

    /** 已通过可用量校验的库存锁定计划 */
    private record LockPlan(Long stockId, WmsStockAllocation allocation) {
    }
}
