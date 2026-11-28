package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.dto.WmsCheckResult;

import java.util.List;

/**
 * 复核任务服务层
 */
public interface IWmsCheckTaskService {

    /**
     * 按主键查询复核任务
     *
     * @param id 复核任务ID
     * @return 复核任务，不存在时返回null
     */
    WmsCheckTask getTask(Long id);

    /**
     * 查询复核任务列表
     *
     * @param query 查询条件
     * @return 复核任务列表
     */
    List<WmsCheckTask> listTasks(WmsCheckTask query);

    /**
     * 提交复核结果，数量一致时出库单进入已复核
     *
     * @param checkNo 复核单号
     * @param actualQty 实复核数量
     * @param remark 异常说明
     * @param username 当前用户名
     * @return 复核单号、复核状态及出库单状态
     */
    WmsCheckResult submit(String checkNo, Integer actualQty, String remark, String username);
}
