package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.dto.WmsPickResult;

import java.util.List;

/**
 * 拣货任务服务层
 */
public interface IWmsPickTaskService {

    /**
     * 按主键查询拣货任务
     *
     * @param id 拣货任务ID
     * @return 拣货任务，不存在时返回null
     */
    WmsPickTask getTask(Long id);

    /**
     * 查询拣货任务列表
     *
     * @param query 查询条件
     * @return 拣货任务列表
     */
    List<WmsPickTask> listTasks(WmsPickTask query);

    /**
     * 开始拣货
     *
     * @param taskNo 拣货任务号
     * @param username 当前用户名
     * @return 拣货任务号及出库单状态
     */
    WmsPickResult start(String taskNo, String username);

    /**
     * 完成拣货，订单任务全部完成时生成复核任务
     *
     * @param taskNo 拣货任务号
     * @param pickedQty 实拣数量
     * @param username 当前用户名
     * @return 拣货任务号、出库单状态及复核单号
     */
    WmsPickResult complete(String taskNo, Integer pickedQty, String username);
}
