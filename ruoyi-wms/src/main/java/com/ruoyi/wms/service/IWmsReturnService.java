package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.dto.WmsReturnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectResult;

import java.util.List;

/**
 * 退货入库服务层
 */
public interface IWmsReturnService {

    /**
     * 签收退货包裹并按 SKU 生成退货单
     *
     * @param request 退货创建请求
     * @param username 当前用户名
     * @return 生成的退货单号列表
     */
    List<String> createReturns(WmsReturnCreateRequest request, String username);

    /**
     * 按主键查询退货单
     *
     * @param id 退货单ID
     * @return 退货单，不存在时返回null
     */
    WmsReturnIn getReturn(Long id);

    /**
     * 查询退货单列表
     *
     * @param query 查询条件
     * @return 退货单列表
     */
    List<WmsReturnIn> listReturns(WmsReturnIn query);

    /**
     * 验货并推进退货单状态
     *
     * @param returnNo 退货单号
     * @param request 验货请求
     * @return 验货结果及可再售时生成的上架任务号
     */
    WmsReturnInspectResult inspect(String returnNo, WmsReturnInspectRequest request);
}
