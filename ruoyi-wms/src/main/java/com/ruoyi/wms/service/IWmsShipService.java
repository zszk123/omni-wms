package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsShip;
import com.ruoyi.wms.domain.dto.WmsShipCreateRequest;
import com.ruoyi.wms.domain.dto.WmsShipResult;

import java.util.List;

/**
 * 发运服务层
 */
public interface IWmsShipService {

    /**
     * 提交发运，扣减库存并写入发货流水
     *
     * @param request 发运创建请求
     * @param username 当前用户名
     * @return 发运单号列表及发货时间
     */
    WmsShipResult createShip(WmsShipCreateRequest request, String username);

    /**
     * 按主键查询发运单
     *
     * @param id 发运单ID
     * @return 发运单，不存在时返回null
     */
    WmsShip getShip(Long id);

    /**
     * 查询发运单列表
     *
     * @param query 查询条件
     * @return 发运单列表
     */
    List<WmsShip> listShips(WmsShip query);
}
