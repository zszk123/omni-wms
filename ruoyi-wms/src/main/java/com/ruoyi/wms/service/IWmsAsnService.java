package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.dto.WmsAsnCreateRequest;

import java.util.List;

/**
 * 到货预约服务层
 */
public interface IWmsAsnService {

    /**
     * 创建到货预约及明细
     *
     * @param request 预约创建请求
     * @param username 当前用户名
     * @return 预约单号
     */
    String createAsn(WmsAsnCreateRequest request, String username);

    /**
     * 查询预约主单并填充明细
     *
     * @param id 预约主键ID
     * @return 预约主单及明细，不存在时返回null
     */
    WmsAsn getAsn(Long id);

    /**
     * 查询预约主单列表
     *
     * @param query 查询条件
     * @return 预约主单列表
     */
    List<WmsAsn> listAsn(WmsAsn query);
}
