package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsOutOrderDetail;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsOutAllocateResult;
import com.ruoyi.wms.domain.dto.WmsOutOrderCreateRequest;
import com.ruoyi.wms.domain.dto.WmsOutOrderDetailRequest;
import com.ruoyi.wms.domain.dto.WmsStockAllocateCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocateItem;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.domain.dto.WmsStockAllocationResult;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsOutOrderDetailMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.IWmsOutOrderService;
import com.ruoyi.wms.service.IWmsStockService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 出库单服务实现
 */
@Service
public class WmsOutOrderServiceImpl implements IWmsOutOrderService {
    /** 启用状态 */
    private static final int STATUS_ENABLED = 1;
    /** 订单状态：待分配 */
    private static final int ORDER_STATUS_WAITING = 1;
    /** 订单状态：已分配 */
    private static final int ORDER_STATUS_ALLOCATED = 2;
    /** 订单状态：已发货 */
    private static final int ORDER_STATUS_SHIPPED = 6;
    /** 订单状态：已取消 */
    private static final int ORDER_STATUS_CANCELLED = 7;
    /** 缺货标记：正常 */
    private static final int SHORTAGE_NORMAL = 0;
    /** 缺货标记：缺货 */
    private static final int SHORTAGE_YES = 1;
    /** 拣货任务状态：待拣 */
    private static final int PICK_STATUS_WAITING = 1;

    @Autowired
    private WmsOutOrderMapper outOrderMapper;

    @Autowired
    private WmsOutOrderDetailMapper outOrderDetailMapper;

    @Autowired
    private WmsPickTaskMapper pickTaskMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Autowired
    private WmsItemMapper itemMapper;

    @Autowired
    private IWmsStockService stockService;

    @Override
    @Transactional
    public String createOrder(WmsOutOrderCreateRequest request, String username) {
        WmsWarehouse warehouse = warehouseMapper.selectWarehouseById(request.getWarehouseId());
        if (warehouse == null || !Integer.valueOf(STATUS_ENABLED).equals(warehouse.getStatus())) {
            throw new ServiceException("仓库不存在或已停用");
        }
        for (WmsOutOrderDetailRequest detail : request.getDetails()) {
            WmsItem item = itemMapper.selectItemById(detail.getItemId());
            if (item == null || !Integer.valueOf(STATUS_ENABLED).equals(item.getStatus())) {
                throw new ServiceException("SKU不存在或已停用");
            }
        }

        WmsOutOrder order = new WmsOutOrder();
        order.setOrderNo(WmsNoGenerator.next("CK"));
        order.setExtOrderNo(request.getExtOrderNo());
        order.setWarehouseId(request.getWarehouseId());
        order.setReceiverName(request.getReceiverName());
        order.setReceiverPhone(request.getReceiverPhone());
        order.setReceiverAddress(request.getReceiverAddress());
        order.setPriority(request.getPriority() == null ? 0 : request.getPriority());
        order.setExpectShipDate(request.getExpectShipDate());
        order.setStatus(ORDER_STATUS_WAITING);
        order.setShortageFlag(SHORTAGE_NORMAL);
        order.setCreateBy(username);
        outOrderMapper.insertOrder(order);

        for (WmsOutOrderDetailRequest detailRequest : request.getDetails()) {
            WmsOutOrderDetail detail = new WmsOutOrderDetail();
            detail.setOrderNo(order.getOrderNo());
            detail.setItemId(detailRequest.getItemId());
            detail.setBatchNo(detailRequest.getBatchNo());
            detail.setOrderQty(detailRequest.getOrderQty());
            outOrderDetailMapper.insertDetail(detail);
        }
        return order.getOrderNo();
    }

    @Override
    public WmsOutOrder getOrder(Long id) {
        WmsOutOrder order = outOrderMapper.selectOrderById(id);
        if (order == null) {
            return null;
        }
        order.setDetails(outOrderDetailMapper.selectByOrderNo(order.getOrderNo()));
        order.setPickTasks(pickTaskMapper.selectByOrderNo(order.getOrderNo()));
        return order;
    }

    @Override
    public List<WmsOutOrder> listOrders(WmsOutOrder query) {
        return outOrderMapper.selectOrderList(query);
    }

    @Override
    @Transactional
    public WmsOutAllocateResult allocate(String orderNo) {
        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(orderNo);
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }
        if (!Integer.valueOf(ORDER_STATUS_WAITING).equals(order.getStatus())) {
            throw new ServiceException("出库单状态不允许分配");
        }
        List<WmsOutOrderDetail> details = outOrderDetailMapper.selectByOrderNo(orderNo);
        if (details.isEmpty()) {
            throw new ServiceException("出库单明细为空");
        }

        WmsStockAllocateCommand command = new WmsStockAllocateCommand();
        command.setWarehouseId(order.getWarehouseId());
        command.setOrderNo(orderNo);
        List<WmsStockAllocateItem> items = new ArrayList<>();
        for (WmsOutOrderDetail detail : details) {
            WmsStockAllocateItem item = new WmsStockAllocateItem();
            item.setDetailId(detail.getId());
            item.setItemId(detail.getItemId());
            item.setBatchNo(detail.getBatchNo());
            item.setQty(detail.getOrderQty());
            items.add(item);
        }
        command.setItems(items);

        WmsStockAllocationResult stockResult = stockService.allocate(command);
        WmsOutAllocateResult result = new WmsOutAllocateResult();
        result.setOrderNo(orderNo);

        if (!stockResult.isSuccess()) {
            if (outOrderMapper.updateShortageFlag(orderNo, SHORTAGE_YES) != 1) {
                throw new ServiceException("缺货标记更新失败");
            }
            result.setSuccess(false);
            result.setStatus(ORDER_STATUS_WAITING);
            result.setShortageFlag(SHORTAGE_YES);
            result.setShortages(stockResult.getShortages());
            return result;
        }

        int sortNo = 1;
        for (WmsStockAllocation allocation : stockResult.getAllocations()) {
            WmsPickTask task = new WmsPickTask();
            task.setTaskNo(WmsNoGenerator.next("JH"));
            task.setOrderNo(orderNo);
            task.setDetailId(allocation.getDetailId());
            task.setItemId(allocation.getItemId());
            task.setBatchNo(allocation.getBatchNo());
            task.setLocationCode(allocation.getLocationCode());
            task.setPickQty(allocation.getQty());
            task.setPickedQty(0);
            task.setSortNo(sortNo++);
            task.setStatus(PICK_STATUS_WAITING);
            pickTaskMapper.insertTask(task);
            result.getTasks().add(task);
        }

        if (outOrderMapper.updateShortageFlag(orderNo, SHORTAGE_NORMAL) != 1) {
            throw new ServiceException("缺货标记更新失败");
        }
        if (outOrderMapper.updateStatus(orderNo, ORDER_STATUS_ALLOCATED) != 1) {
            throw new ServiceException("出库单状态更新失败");
        }
        result.setSuccess(true);
        result.setStatus(ORDER_STATUS_ALLOCATED);
        result.setShortageFlag(SHORTAGE_NORMAL);
        return result;
    }

    @Override
    @Transactional
    public void cancel(String orderNo) {
        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(orderNo);
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }
        if (Integer.valueOf(ORDER_STATUS_SHIPPED).equals(order.getStatus())) {
            throw new ServiceException("已发货订单不能取消");
        }
        if (Integer.valueOf(ORDER_STATUS_CANCELLED).equals(order.getStatus())) {
            throw new ServiceException("出库单已取消");
        }

        // 尚未发运的拣货任务仍占用锁定量，取消时一次性释放
        List<WmsPickTask> tasks = pickTaskMapper.selectByOrderNo(orderNo);
        List<WmsStockAllocation> allocations = new ArrayList<>();
        for (WmsPickTask task : tasks) {
            if (Integer.valueOf(PICK_STATUS_WAITING).equals(task.getStatus())
                    || Integer.valueOf(2).equals(task.getStatus())
                    || Integer.valueOf(3).equals(task.getStatus())) {
                WmsStockAllocation allocation = new WmsStockAllocation();
                allocation.setDetailId(task.getDetailId());
                allocation.setItemId(task.getItemId());
                allocation.setBatchNo(task.getBatchNo());
                allocation.setLocationCode(task.getLocationCode());
                allocation.setQty(task.getPickQty());
                allocations.add(allocation);
            }
        }
        if (!allocations.isEmpty()) {
            stockService.release(order.getWarehouseId(), allocations);
        }
        pickTaskMapper.cancelPendingByOrder(orderNo);
        if (outOrderMapper.updateStatus(orderNo, ORDER_STATUS_CANCELLED) != 1) {
            throw new ServiceException("出库单取消失败");
        }
    }
}
