package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsWaveCreateRequest;

import java.util.List;

/**
 * 波次服务层
 */
public interface IWmsWaveService {

    /**
     * 创建波次并绑定订单拣货任务
     *
     * @param request 波次创建请求
     * @param username 当前用户名
     * @return 波次号
     */
    String createWave(WmsWaveCreateRequest request, String username);

    /**
     * 查询波次及拣货任务
     *
     * @param id 波次ID
     * @return 波次，不存在时返回null
     */
    WmsWave getWave(Long id);

    /**
     * 查询波次列表
     *
     * @param query 查询条件
     * @return 波次列表
     */
    List<WmsWave> listWaves(WmsWave query);
}
