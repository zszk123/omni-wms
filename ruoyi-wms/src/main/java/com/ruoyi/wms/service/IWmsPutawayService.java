package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.dto.WmsPutawayResult;

import java.util.List;

/**
 * 上架任务服务层
 */
public interface IWmsPutawayService {

    /**
     * 按主键查询上架任务
     *
     * @param id 上架任务ID
     * @return 上架任务，不存在时返回null
     */
    WmsPutawayTask getTask(Long id);

    /**
     * 查询上架任务列表
     *
     * @param query 查询条件
     * @return 上架任务列表
     */
    List<WmsPutawayTask> listTasks(WmsPutawayTask query);

    /**
     * 领取上架任务
     *
     * @param taskNo 上架任务号
     * @param username 当前用户名
     * @return 上架任务及状态
     */
    WmsPutawayResult claim(String taskNo, String username);

    /**
     * 完成上架并增加库存
     *
     * @param taskNo 上架任务号
     * @param actualLoc 实际上架库位
     * @param username 当前用户名
     * @return 上架任务及来源单状态
     */
    WmsPutawayResult complete(String taskNo, String actualLoc, String username);
}
