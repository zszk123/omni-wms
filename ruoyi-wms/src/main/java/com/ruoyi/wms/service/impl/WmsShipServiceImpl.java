package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsShip;
import com.ruoyi.wms.domain.dto.WmsShipCreateRequest;
import com.ruoyi.wms.domain.dto.WmsShipPackageRequest;
import com.ruoyi.wms.domain.dto.WmsShipResult;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsShipMapper;
import com.ruoyi.wms.service.IWmsShipService;
import com.ruoyi.wms.service.IWmsStockService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 发运服务实现
 */
@Service
public class WmsShipServiceImpl implements IWmsShipService {
    /** 出库单状态：待复核 */
    private static final int ORDER_STATUS_CHECKING = 4;
    /** 出库单状态：已复核 */
    private static final int ORDER_STATUS_CHECKED = 5;
    /** 出库单状态：已发货 */
    private static final int ORDER_STATUS_SHIPPED = 6;
    /** 出库单状态：已取消 */
    private static final int ORDER_STATUS_CANCELLED = 7;
    /** 复核任务状态：异常 */
    private static final int CHECK_STATUS_ABNORMAL = 3;
    /** 拣货任务状态：已完成 */
    private static final int PICK_STATUS_FINISHED = 3;

    @Autowired
    private WmsShipMapper shipMapper;

    @Autowired
    private WmsOutOrderMapper outOrderMapper;

    @Autowired
    private WmsCheckTaskMapper checkTaskMapper;

    @Autowired
    private WmsPickTaskMapper pickTaskMapper;

    @Autowired
    private IWmsStockService stockService;

    @Override
    @Transactional
    public WmsShipResult createShip(WmsShipCreateRequest request, String username) {
        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(request.getOrderNo());
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }
        if (Integer.valueOf(ORDER_STATUS_SHIPPED).equals(order.getStatus())) {
            throw new ServiceException("订单已发运，请勿重复发运");
        }
        if (Integer.valueOf(ORDER_STATUS_CANCELLED).equals(order.getStatus())) {
            throw new ServiceException("订单已取消");
        }
        if (Integer.valueOf(ORDER_STATUS_CHECKING).equals(order.getStatus()) && hasAbnormalCheck(order.getOrderNo())) {
            throw new ServiceException("复核异常，不能发货");
        }
        if (!Integer.valueOf(ORDER_STATUS_CHECKED).equals(order.getStatus())) {
            throw new ServiceException("订单非已复核");
        }

        Set<String> trackingNos = new HashSet<>();
        for (WmsShipPackageRequest pkg : request.getPackages()) {
            if (!trackingNos.add(pkg.getTrackingNo())) {
                throw new ServiceException("运单号重复：" + pkg.getTrackingNo());
            }
            if (shipMapper.selectByTrackingNo(pkg.getTrackingNo()) != null) {
                throw new ServiceException("运单号重复：" + pkg.getTrackingNo());
            }
        }

        List<WmsStockAllocation> allocations = buildShipAllocations(pickTaskMapper.selectByOrderNo(order.getOrderNo()));
        if (allocations.isEmpty()) {
            throw new ServiceException("订单没有可发货的拣货任务");
        }
        stockService.ship(order.getWarehouseId(), order.getOrderNo(), allocations, username);

        Date shipTime = new Date();
        List<String> shipNos = new ArrayList<>(request.getPackages().size());
        for (WmsShipPackageRequest pkg : request.getPackages()) {
            WmsShip ship = new WmsShip();
            ship.setShipNo(WmsNoGenerator.next("FY"));
            ship.setOrderNo(order.getOrderNo());
            ship.setCarrier(pkg.getCarrier());
            ship.setTrackingNo(pkg.getTrackingNo());
            ship.setWeight(pkg.getWeight());
            ship.setShipTime(shipTime);
            if (shipMapper.insertShip(ship) != 1) {
                throw new ServiceException("发运单保存失败");
            }
            shipNos.add(ship.getShipNo());
        }

        if (outOrderMapper.updateStatus(order.getOrderNo(), ORDER_STATUS_SHIPPED) != 1) {
            throw new ServiceException("出库单状态更新失败");
        }

        WmsShipResult result = new WmsShipResult();
        result.setShipNos(shipNos);
        result.setShipTime(shipTime);
        return result;
    }

    @Override
    public WmsShip getShip(Long id) {
        return shipMapper.selectShipById(id);
    }

    @Override
    public List<WmsShip> listShips(WmsShip query) {
        return shipMapper.selectShipList(query);
    }

    /**
     * 判断出库单是否存在复核异常任务
     *
     * @param orderNo 出库单号
     * @return 存在异常复核任务时返回true
     */
    private boolean hasAbnormalCheck(String orderNo) {
        for (WmsCheckTask task : checkTaskMapper.selectByOrderNo(orderNo)) {
            if (Integer.valueOf(CHECK_STATUS_ABNORMAL).equals(task.getStatus())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 将已完成拣货任务转换为发运扣减明细
     *
     * @param tasks 出库单下的拣货任务
     * @return 发运分配明细
     */
    private List<WmsStockAllocation> buildShipAllocations(List<WmsPickTask> tasks) {
        List<WmsStockAllocation> allocations = new ArrayList<>();
        for (WmsPickTask task : tasks) {
            if (!Integer.valueOf(PICK_STATUS_FINISHED).equals(task.getStatus())) {
                continue;
            }
            WmsStockAllocation allocation = new WmsStockAllocation();
            allocation.setDetailId(task.getDetailId());
            allocation.setItemId(task.getItemId());
            allocation.setBatchNo(task.getBatchNo());
            allocation.setLocationCode(task.getLocationCode());
            allocation.setQty(task.getPickQty());
            allocations.add(allocation);
        }
        return allocations;
    }
}
