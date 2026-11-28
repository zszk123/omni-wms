package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.dto.WmsReceiveCreateRequest;

import java.util.List;

/**
 * 收货服务层
 */
public interface IWmsReceiveService {

    /**
     * 锁定预约并提交完整收货明细
     *
     * @param request 收货提交请求
     * @param username 当前用户名
     * @return 收货单号
     */
    String submitReceive(WmsReceiveCreateRequest request, String username);

    /**
     * 查询收货主单并填充明细
     *
     * @param id 收货主键ID
     * @return 收货主单及明细，不存在时返回null
     */
    WmsReceive getReceive(Long id);

    /**
     * 查询收货主单列表
     *
     * @param query 查询条件
     * @return 收货主单列表
     */
    List<WmsReceive> listReceive(WmsReceive query);

    /**
     * 更新收货状态，供质检和上架流程使用
     *
     * @param receiveNo 收货单号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateReceiveStatus(String receiveNo, Integer status);
}
