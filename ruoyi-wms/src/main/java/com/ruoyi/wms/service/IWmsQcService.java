package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsQcRecord;
import com.ruoyi.wms.domain.dto.WmsQcResult;
import com.ruoyi.wms.domain.dto.WmsQcSubmitRequest;

import java.util.List;

/**
 * 质检服务层
 */
public interface IWmsQcService {

    /**
     * 锁定收货单并提交完整质检明细
     *
     * @param request 质检提交请求
     * @param username 当前用户名
     * @return 质检单号及上架任务号
     */
    WmsQcResult submitQc(WmsQcSubmitRequest request, String username);

    /**
     * 按主键查询质检记录
     *
     * @param id 质检记录ID
     * @return 质检记录，不存在时返回null
     */
    WmsQcRecord getQc(Long id);

    /**
     * 查询质检记录列表
     *
     * @param query 查询条件
     * @return 质检记录列表
     */
    List<WmsQcRecord> listQc(WmsQcRecord query);
}
