package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.dto.WmsPutawayResult;
import com.ruoyi.wms.domain.dto.WmsStockChangeCommand;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.mapper.WmsReturnInMapper;
import com.ruoyi.wms.service.IWmsPutawayService;
import com.ruoyi.wms.service.IWmsStockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 上架任务服务实现
 */
@Service
public class WmsPutawayServiceImpl implements IWmsPutawayService {
    /** 来源类型：采购收货 */
    private static final int SOURCE_TYPE_RECEIVE = 1;
    /** 来源类型：退货 */
    private static final int SOURCE_TYPE_RETURN = 2;
    /** 上架待处理状态 */
    private static final int PUTAWAY_STATUS_WAITING = 1;
    /** 上架进行中状态 */
    private static final int PUTAWAY_STATUS_PROCESSING = 2;
    /** 来源单待完成状态 */
    private static final int SOURCE_STATUS_PENDING = 2;
    /** 来源单已完成状态 */
    private static final int SOURCE_STATUS_COMPLETED = 3;

    @Autowired
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Autowired
    private WmsLocationMapper locationMapper;

    @Autowired
    private WmsReceiveMapper receiveMapper;

    @Autowired
    private WmsReturnInMapper returnInMapper;

    @Autowired
    private IWmsStockService stockService;

    @Override
    public WmsPutawayTask getTask(Long id) {
        return putawayTaskMapper.selectPutawayTaskById(id);
    }

    @Override
    public List<WmsPutawayTask> listTasks(WmsPutawayTask query) {
        return putawayTaskMapper.selectPutawayTaskList(query);
    }

    @Override
    @Transactional
    public WmsPutawayResult claim(String taskNo, String username) {
        WmsPutawayTask task = putawayTaskMapper.selectByNoForUpdate(taskNo);
        if (task == null) {
            throw new ServiceException("上架任务不存在");
        }
        if (!Integer.valueOf(PUTAWAY_STATUS_WAITING).equals(task.getStatus())) {
            throw new ServiceException("上架任务状态不允许领取");
        }
        if (putawayTaskMapper.claimTask(taskNo, username) != 1) {
            throw new ServiceException("上架任务领取失败");
        }

        WmsPutawayResult result = new WmsPutawayResult();
        result.setTaskNo(taskNo);
        result.setStatus(PUTAWAY_STATUS_PROCESSING);
        result.setSourceType(task.getSourceType());
        result.setSourceNo(task.getSourceNo());
        result.setSourceStatus(SOURCE_STATUS_PENDING);
        return result;
    }

    @Override
    @Transactional
    public WmsPutawayResult complete(String taskNo, String actualLoc, String username) {
        WmsPutawayTask task = putawayTaskMapper.selectByNoForUpdate(taskNo);
        if (task == null) {
            throw new ServiceException("上架任务不存在");
        }
        if (!Integer.valueOf(PUTAWAY_STATUS_PROCESSING).equals(task.getStatus())) {
            throw new ServiceException("上架任务状态不允许完成");
        }
        if (!username.equals(task.getAssignUser())) {
            throw new ServiceException("只能由领取人完成上架");
        }

        WmsLocation location = locationMapper.selectEnabledByCode(actualLoc);
        if (location == null) {
            throw new ServiceException("库位不存在或已停用");
        }
        Long warehouseId = resolveSourceWarehouse(task);

        if (!location.getWarehouseId().equals(warehouseId)) {
            throw new ServiceException("库位不属于来源仓库");
        }

        // 先完成库存入库，再推进上架任务和来源单，保证同一事务内库存与单据一致
        WmsStockChangeCommand command = new WmsStockChangeCommand();
        command.setWarehouseId(warehouseId);
        command.setLocationCode(actualLoc);
        command.setItemId(task.getItemId());
        command.setBatchNo(task.getBatchNo());
        command.setQty(task.getQty());
        command.setBizNo(task.getTaskNo());
        command.setOperator(username);
        stockService.increase(command);

        if (putawayTaskMapper.completeTask(taskNo, actualLoc, username, new Date()) != 1) {
            throw new ServiceException("上架任务状态更新失败");
        }

        int sourceStatus = SOURCE_STATUS_PENDING;
        if (putawayTaskMapper.countUnfinishedBySource(task.getSourceType(), task.getSourceNo()) == 0) {
            completeSource(task);
            sourceStatus = SOURCE_STATUS_COMPLETED;
        }

        WmsPutawayResult result = new WmsPutawayResult();
        result.setTaskNo(taskNo);
        result.setStatus(SOURCE_STATUS_COMPLETED);
        result.setSourceType(task.getSourceType());
        result.setSourceNo(task.getSourceNo());
        result.setSourceStatus(sourceStatus);
        return result;
    }

    /** 解析上架任务来源单所属仓库，并锁定未完成的来源单 */
    private Long resolveSourceWarehouse(WmsPutawayTask task) {
        if (Integer.valueOf(SOURCE_TYPE_RECEIVE).equals(task.getSourceType())) {
            WmsReceive receive = receiveMapper.selectByNoForUpdate(task.getSourceNo());
            if (receive == null) {
                throw new ServiceException("收货单不存在");
            }
            if (!Integer.valueOf(SOURCE_STATUS_PENDING).equals(receive.getStatus())) {
                throw new ServiceException("收货单状态不允许上架");
            }
            return receive.getWarehouseId();
        }
        if (Integer.valueOf(SOURCE_TYPE_RETURN).equals(task.getSourceType())) {
            WmsReturnIn returnIn = returnInMapper.selectByNoForUpdate(task.getSourceNo());
            if (returnIn == null) {
                throw new ServiceException("退货单不存在");
            }
            if (!Integer.valueOf(SOURCE_STATUS_PENDING).equals(returnIn.getStatus())) {
                throw new ServiceException("退货单状态不允许上架");
            }
            return returnIn.getWarehouseId();
        }
        throw new ServiceException("上架任务来源类型无效");
    }

    /** 全部上架任务完成后完成来源单 */
    private void completeSource(WmsPutawayTask task) {
        if (Integer.valueOf(SOURCE_TYPE_RECEIVE).equals(task.getSourceType())) {
            if (receiveMapper.updateReceiveStatus(task.getSourceNo(), SOURCE_STATUS_COMPLETED) != 1) {
                throw new ServiceException("收货单状态更新失败");
            }
            return;
        }
        if (returnInMapper.updateStatus(task.getSourceNo(), SOURCE_STATUS_COMPLETED) != 1) {
            throw new ServiceException("退货单状态更新失败");
        }
    }
}
