package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsInventoryDetail;
import com.ruoyi.wms.domain.WmsInventoryPlan;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsInventoryPlanCreateRequest;
import com.ruoyi.wms.domain.dto.WmsInventorySubmitRequest;
import com.ruoyi.wms.domain.dto.WmsStockAdjustCommand;
import com.ruoyi.wms.mapper.WmsInventoryDetailMapper;
import com.ruoyi.wms.mapper.WmsInventoryPlanMapper;
import com.ruoyi.wms.mapper.WmsStockMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.IWmsInventoryPlanService;
import com.ruoyi.wms.service.IWmsStockService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 盘点计划服务实现
 */
@Service
public class WmsInventoryPlanServiceImpl implements IWmsInventoryPlanService {
    /** 基础资料启用状态 */
    private static final int STATUS_ENABLED = 1;
    /** 盘点类型：全盘 */
    private static final int PLAN_TYPE_ALL = 1;
    /** 盘点类型：按范围盘 */
    private static final int PLAN_TYPE_SCOPE = 2;
    /** 盲盘标记：盲盘 */
    private static final int BLIND_FLAG_YES = 1;
    /** 计划状态：待开始 */
    private static final int PLAN_STATUS_WAITING = 1;
    /** 计划状态：盘点中 */
    private static final int PLAN_STATUS_PROCESSING = 2;
    /** 计划状态：已完成 */
    private static final int PLAN_STATUS_COMPLETED = 3;
    /** 计划状态：已取消 */
    private static final int PLAN_STATUS_CANCELLED = 4;

    @Autowired
    private WmsInventoryPlanMapper planMapper;

    @Autowired
    private WmsInventoryDetailMapper detailMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Autowired
    private WmsStockMapper stockMapper;

    @Autowired
    private IWmsStockService stockService;

    @Override
    @Transactional
    public String createPlan(WmsInventoryPlanCreateRequest request, String username) {
        WmsWarehouse warehouse = warehouseMapper.selectWarehouseById(request.getWarehouseId());
        if (warehouse == null || !Integer.valueOf(STATUS_ENABLED).equals(warehouse.getStatus())) {
            throw new ServiceException("仓库不存在或已停用");
        }
        if (!Integer.valueOf(PLAN_TYPE_ALL).equals(request.getPlanType())
                && !Integer.valueOf(PLAN_TYPE_SCOPE).equals(request.getPlanType())) {
            throw new ServiceException("盘点类型无效");
        }
        if (!Integer.valueOf(0).equals(request.getBlindFlag())
                && !Integer.valueOf(BLIND_FLAG_YES).equals(request.getBlindFlag())) {
            throw new ServiceException("盲盘标记无效");
        }
        String scopePrefix = null;
        if (Integer.valueOf(PLAN_TYPE_SCOPE).equals(request.getPlanType())) {
            if (request.getScopePrefix() == null || request.getScopePrefix().isBlank()) {
                throw new ServiceException("范围盘点必须指定库位编码前缀");
            }
            scopePrefix = request.getScopePrefix().trim();
        }

        WmsInventoryPlan plan = new WmsInventoryPlan();
        plan.setPlanNo(WmsNoGenerator.next("PD"));
        plan.setWarehouseId(warehouse.getId());
        plan.setPlanType(request.getPlanType());
        plan.setBlindFlag(request.getBlindFlag());
        plan.setScopePrefix(scopePrefix);
        plan.setStatus(PLAN_STATUS_WAITING);
        plan.setCreateBy(username);
        if (planMapper.insertPlan(plan) != 1) {
            throw new ServiceException("盘点计划创建失败");
        }
        return plan.getPlanNo();
    }

    @Override
    public WmsInventoryPlan getPlan(Long id) {
        WmsInventoryPlan plan = planMapper.selectPlanById(id);
        if (plan == null) {
            return null;
        }
        List<WmsInventoryDetail> details = detailMapper.selectDetailsByPlanNo(plan.getPlanNo());
        // 盲盘在计划完成前不向盘点员暴露账面数量与差异数量
        if (Integer.valueOf(BLIND_FLAG_YES).equals(plan.getBlindFlag())
                && !Integer.valueOf(PLAN_STATUS_COMPLETED).equals(plan.getStatus())) {
            details.forEach(detail -> {
                detail.setBookQty(null);
                detail.setDiffQty(null);
            });
        }
        plan.setDetails(details);
        return plan;
    }

    @Override
    public List<WmsInventoryPlan> listPlans(WmsInventoryPlan query) {
        return planMapper.selectPlanList(query);
    }

    @Override
    @Transactional
    public void startPlan(String planNo) {
        WmsInventoryPlan plan = lockPlan(planNo);
        if (!Integer.valueOf(PLAN_STATUS_WAITING).equals(plan.getStatus())) {
            throw new ServiceException("盘点计划状态不允许开始");
        }
        // 锁定范围内库存行，保证账面快照与提交时刻的库存一致
        String scopePrefix = plan.getScopePrefix() == null ? "" : plan.getScopePrefix();
        List<WmsStock> stocks = stockMapper.selectByLocationPrefixForUpdate(plan.getWarehouseId(), scopePrefix);
        if (stocks.isEmpty()) {
            throw new ServiceException("盘点范围内无库存");
        }
        List<WmsInventoryDetail> details = stocks.stream().map(stock -> {
            WmsInventoryDetail detail = new WmsInventoryDetail();
            detail.setPlanNo(planNo);
            detail.setLocationCode(stock.getLocationCode());
            detail.setItemId(stock.getItemId());
            detail.setBatchNo(stock.getBatchNo());
            detail.setBookQty(stock.getQty());
            detail.setStatus(WmsInventoryDetail.STATUS_PENDING);
            return detail;
        }).toList();
        if (detailMapper.batchInsertDetails(details) != details.size()) {
            throw new ServiceException("盘点明细生成失败");
        }
        if (planMapper.updatePlanStatus(planNo, PLAN_STATUS_WAITING, PLAN_STATUS_PROCESSING) != 1) {
            throw new ServiceException("盘点计划开始失败");
        }
    }

    @Override
    @Transactional
    public void submitDetail(String planNo, Long detailId, WmsInventorySubmitRequest request,
            String username) {
        if (request == null || request.getActualQty() == null || request.getActualQty() < 0) {
            throw new ServiceException("实盘数量不能小于0");
        }
        WmsInventoryPlan plan = lockPlan(planNo);
        if (!Integer.valueOf(PLAN_STATUS_PROCESSING).equals(plan.getStatus())) {
            throw new ServiceException("盘点计划不在盘点中");
        }
        WmsInventoryDetail detail = lockDetail(planNo, detailId);
        if (!Integer.valueOf(WmsInventoryDetail.STATUS_PENDING).equals(detail.getStatus())) {
            throw new ServiceException("盘点明细已盘点");
        }
        boolean hasDiff = !request.getActualQty().equals(detail.getBookQty());
        if (hasDiff && (request.getReason() == null || request.getReason().isBlank())) {
            throw new ServiceException("实盘与账面不一致时必须填写差异原因");
        }
        if (detailMapper.submitDetail(detailId, request.getActualQty(), request.getReason(), username,
                new Date()) != 1) {
            throw new ServiceException("盘点明细提交失败");
        }
    }

    @Override
    @Transactional
    public void adjustDetail(String planNo, Long detailId, String username) {
        WmsInventoryPlan plan = lockPlan(planNo);
        if (!Integer.valueOf(PLAN_STATUS_PROCESSING).equals(plan.getStatus())) {
            throw new ServiceException("盘点计划不在盘点中");
        }
        WmsInventoryDetail detail = lockDetail(planNo, detailId);
        if (!Integer.valueOf(WmsInventoryDetail.STATUS_COUNTED).equals(detail.getStatus())) {
            throw new ServiceException("仅已盘明细允许调整库存");
        }
        if (detail.getActualQty() == null) {
            throw new ServiceException("实盘数量为空");
        }
        if (!detail.getActualQty().equals(detail.getBookQty())) {
            WmsStockAdjustCommand command = new WmsStockAdjustCommand();
            command.setWarehouseId(plan.getWarehouseId());
            command.setLocationCode(detail.getLocationCode());
            command.setItemId(detail.getItemId());
            command.setBatchNo(detail.getBatchNo());
            command.setBookQty(detail.getBookQty());
            command.setActualQty(detail.getActualQty());
            command.setBizNo(planNo);
            command.setOperator(username);
            stockService.adjust(command);
        }
        if (detailMapper.adjustDetail(detailId, username, new Date()) != 1) {
            throw new ServiceException("盘点明细调整失败");
        }
    }

    @Override
    @Transactional
    public void finishPlan(String planNo) {
        WmsInventoryPlan plan = lockPlan(planNo);
        if (!Integer.valueOf(PLAN_STATUS_PROCESSING).equals(plan.getStatus())) {
            throw new ServiceException("盘点计划不在盘点中");
        }
        if (detailMapper.countByPlanNoAndStatus(planNo, WmsInventoryDetail.STATUS_PENDING) > 0) {
            throw new ServiceException("存在未盘点明细，不能完成盘点");
        }
        if (detailMapper.countDiffByPlanNo(planNo) > 0) {
            throw new ServiceException("存在未调整库存的差异明细，不能完成盘点");
        }
        // 零差异明细无需调整库存，直接置为已调整
        detailMapper.updateStatusByPlanNo(planNo, WmsInventoryDetail.STATUS_COUNTED,
                WmsInventoryDetail.STATUS_ADJUSTED);
        if (planMapper.finishPlan(planNo, new Date()) != 1) {
            throw new ServiceException("盘点计划完成失败");
        }
    }

    @Override
    @Transactional
    public void cancelPlan(String planNo) {
        WmsInventoryPlan plan = lockPlan(planNo);
        if (!Integer.valueOf(PLAN_STATUS_WAITING).equals(plan.getStatus())
                && !Integer.valueOf(PLAN_STATUS_PROCESSING).equals(plan.getStatus())) {
            throw new ServiceException("盘点计划状态不允许取消");
        }
        if (detailMapper.countByPlanNoAndStatus(planNo, WmsInventoryDetail.STATUS_ADJUSTED) > 0) {
            throw new ServiceException("已有明细调整库存，不能取消盘点计划");
        }
        if (planMapper.updatePlanStatus(planNo, plan.getStatus(), PLAN_STATUS_CANCELLED) != 1) {
            throw new ServiceException("盘点计划取消失败");
        }
    }

    /** 锁定盘点计划，使同一计划上的状态变更串行执行 */
    private WmsInventoryPlan lockPlan(String planNo) {
        WmsInventoryPlan plan = planMapper.selectPlanByNoForUpdate(planNo);
        if (plan == null) {
            throw new ServiceException("盘点计划不存在");
        }
        return plan;
    }

    /** 锁定盘点明细并校验其归属的盘点计划 */
    private WmsInventoryDetail lockDetail(String planNo, Long detailId) {
        WmsInventoryDetail detail = detailMapper.selectDetailByIdForUpdate(detailId);
        if (detail == null) {
            throw new ServiceException("盘点明细不存在");
        }
        if (!planNo.equals(detail.getPlanNo())) {
            throw new ServiceException("盘点明细不属于该盘点计划");
        }
        return detail;
    }
}
