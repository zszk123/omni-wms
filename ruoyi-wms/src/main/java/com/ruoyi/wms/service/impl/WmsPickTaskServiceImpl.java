package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsPickResult;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWaveMapper;
import com.ruoyi.wms.service.IWmsPickTaskService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 拣货任务服务实现
 */
@Service
public class WmsPickTaskServiceImpl implements IWmsPickTaskService {
    /** 拣货任务状态：待拣 */
    private static final int PICK_STATUS_WAITING = 1;
    /** 拣货任务状态：拣货中 */
    private static final int PICK_STATUS_PICKING = 2;
    /** 订单状态：已分配 */
    private static final int ORDER_STATUS_ALLOCATED = 2;
    /** 订单状态：拣货中 */
    private static final int ORDER_STATUS_PICKING = 3;
    /** 订单状态：待复核 */
    private static final int ORDER_STATUS_CHECKING = 4;
    /** 波次状态：待拣货 */
    private static final int WAVE_STATUS_WAITING = 1;
    /** 波次状态：拣货中 */
    private static final int WAVE_STATUS_PICKING = 2;
    /** 波次状态：已完成 */
    private static final int WAVE_STATUS_COMPLETED = 3;
    /** 复核任务状态：待复核 */
    private static final int CHECK_STATUS_WAITING = 1;

    @Autowired
    private WmsPickTaskMapper pickTaskMapper;

    @Autowired
    private WmsOutOrderMapper outOrderMapper;

    @Autowired
    private WmsWaveMapper waveMapper;

    @Autowired
    private WmsCheckTaskMapper checkTaskMapper;

    @Override
    public WmsPickTask getTask(Long id) {
        return pickTaskMapper.selectTaskById(id);
    }

    @Override
    public List<WmsPickTask> listTasks(WmsPickTask query) {
        return pickTaskMapper.selectPickTaskList(query);
    }

    @Override
    @Transactional
    public WmsPickResult start(String taskNo, String username) {
        WmsPickTask task = pickTaskMapper.selectByNoForUpdate(taskNo);
        if (task == null) {
            throw new ServiceException("拣货任务不存在");
        }
        if (!Integer.valueOf(PICK_STATUS_WAITING).equals(task.getStatus())) {
            throw new ServiceException("拣货任务状态不允许开始");
        }
        if (task.getWaveNo() == null || task.getWaveNo().isEmpty()) {
            throw new ServiceException("拣货任务未加入波次");
        }

        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(task.getOrderNo());
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }
        if (!Integer.valueOf(ORDER_STATUS_ALLOCATED).equals(order.getStatus())
                && !Integer.valueOf(ORDER_STATUS_PICKING).equals(order.getStatus())) {
            throw new ServiceException("出库单状态不允许拣货");
        }

        if (pickTaskMapper.startTask(taskNo, username) != 1) {
            throw new ServiceException("拣货任务开始失败");
        }
        if (Integer.valueOf(ORDER_STATUS_ALLOCATED).equals(order.getStatus())
                && outOrderMapper.updateStatus(order.getOrderNo(), ORDER_STATUS_PICKING) != 1) {
            throw new ServiceException("出库单状态更新失败");
        }

        WmsWave wave = waveMapper.selectByNoForUpdate(task.getWaveNo());
        if (wave == null) {
            throw new ServiceException("波次不存在");
        }
        if (Integer.valueOf(WAVE_STATUS_WAITING).equals(wave.getStatus())
                && waveMapper.updateStatus(wave.getWaveNo(), WAVE_STATUS_PICKING) != 1) {
            throw new ServiceException("波次状态更新失败");
        }

        WmsPickResult result = new WmsPickResult();
        result.setTaskNo(taskNo);
        result.setOrderStatus(ORDER_STATUS_PICKING);
        return result;
    }

    @Override
    @Transactional
    public WmsPickResult complete(String taskNo, Integer pickedQty, String username) {
        WmsPickTask task = pickTaskMapper.selectByNoForUpdate(taskNo);
        if (task == null) {
            throw new ServiceException("拣货任务不存在");
        }
        if (!Integer.valueOf(PICK_STATUS_PICKING).equals(task.getStatus())) {
            throw new ServiceException("拣货任务状态不允许完成");
        }
        if (!username.equals(task.getPickUser())) {
            throw new ServiceException("只能由拣货人完成任务");
        }
        if (!task.getPickQty().equals(pickedQty)) {
            throw new ServiceException("实拣数量必须等于应拣数量");
        }

        if (pickTaskMapper.completeTask(taskNo, pickedQty, new Date()) != 1) {
            throw new ServiceException("拣货任务完成失败");
        }

        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(task.getOrderNo());
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }

        WmsPickResult result = new WmsPickResult();
        result.setTaskNo(taskNo);
        result.setOrderStatus(order.getStatus());

        if (pickTaskMapper.countUnfinishedByOrder(order.getOrderNo()) == 0) {
            // 订单全部拣货完成，生成一条整单复核任务，订单进入待复核
            WmsCheckTask checkTask = new WmsCheckTask();
            checkTask.setCheckNo(WmsNoGenerator.next("FH"));
            checkTask.setOrderNo(order.getOrderNo());
            checkTask.setCheckQty(pickTaskMapper.sumCompletedQtyByOrder(order.getOrderNo()));
            checkTask.setStatus(CHECK_STATUS_WAITING);
            checkTaskMapper.insertCheckTask(checkTask);
            if (outOrderMapper.updateStatus(order.getOrderNo(), ORDER_STATUS_CHECKING) != 1) {
                throw new ServiceException("出库单状态更新失败");
            }
            result.setOrderStatus(ORDER_STATUS_CHECKING);
            result.setCheckNo(checkTask.getCheckNo());
        }

        WmsWave wave = waveMapper.selectByNoForUpdate(task.getWaveNo());
        if (wave == null) {
            throw new ServiceException("波次不存在");
        }
        if (pickTaskMapper.countUnfinishedByWave(wave.getWaveNo()) == 0
                && waveMapper.updateStatus(wave.getWaveNo(), WAVE_STATUS_COMPLETED) != 1) {
            throw new ServiceException("波次状态更新失败");
        }
        return result;
    }
}
