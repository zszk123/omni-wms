package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.dto.WmsOutAllocateResult;
import com.ruoyi.wms.domain.dto.WmsOutOrderCreateRequest;

import java.util.List;

/**
 * 出库单服务层
 */
public interface IWmsOutOrderService {

    /**
     * 创建出库单
     *
     * @param request 出库单创建请求
     * @param username 当前用户名
     * @return 出库单号
     */
    String createOrder(WmsOutOrderCreateRequest request, String username);

    /**
     * 查询出库单及明细、拣货任务
     *
     * @param id 出库单ID
     * @return 出库单，不存在时返回null
     */
    WmsOutOrder getOrder(Long id);

    /**
     * 查询出库单列表
     *
     * @param query 查询条件
     * @return 出库单列表
     */
    List<WmsOutOrder> listOrders(WmsOutOrder query);

    /**
     * 整单库存分配
     *
     * @param orderNo 出库单号
     * @return 分配结果，缺货时返回缺货明细
     */
    WmsOutAllocateResult allocate(String orderNo);

    /**
     * 发货前取消订单并释放库存
     *
     * @param orderNo 出库单号
     */
    void cancel(String orderNo);
}
