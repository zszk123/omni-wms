package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsInventoryPlan;
import com.ruoyi.wms.domain.dto.WmsInventoryPlanCreateRequest;
import com.ruoyi.wms.domain.dto.WmsInventorySubmitRequest;

import java.util.List;

/**
 * 盘点计划服务
 */
public interface IWmsInventoryPlanService {

    /**
     * 创建盘点计划，状态为待开始
     *
     * @param request 盘点计划创建请求
     * @param username 创建人
     * @return 盘点单号
     */
    String createPlan(WmsInventoryPlanCreateRequest request, String username);

    /**
     * 查询盘点计划及明细，盲盘计划完成前不返回账面数量与差异数量
     *
     * @param id 主键ID
     * @return 盘点计划，不存在时返回null
     */
    WmsInventoryPlan getPlan(Long id);

    /**
     * 查询盘点计划列表
     *
     * @param query 盘点单号、仓库、类型和状态查询条件
     * @return 盘点计划列表
     */
    List<WmsInventoryPlan> listPlans(WmsInventoryPlan query);

    /**
     * 开始盘点：锁定范围内库存生成账面快照明细，计划进入盘点中
     *
     * @param planNo 盘点单号
     */
    void startPlan(String planNo);

    /**
     * 取消盘点计划，已有明细调整库存时不允许取消
     *
     * @param planNo 盘点单号
     */
    void cancelPlan(String planNo);

    /**
     * 提交单条明细的实盘结果
     *
     * @param planNo 盘点单号
     * @param detailId 明细ID
     * @param request 实盘数量与差异原因
     * @param username 盘点人
     */
    void submitDetail(String planNo, Long detailId, WmsInventorySubmitRequest request, String username);

    /**
     * 按明细差异调整库存并记录处理人，零差异明细直接标记为已调整
     *
     * @param planNo 盘点单号
     * @param detailId 明细ID
     * @param username 处理人
     */
    void adjustDetail(String planNo, Long detailId, String username);

    /**
     * 完成盘点：要求全部明细已盘且差异均已处理
     *
     * @param planNo 盘点单号
     */
    void finishPlan(String planNo);
}
