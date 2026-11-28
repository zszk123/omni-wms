package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.dto.WmsCheckResult;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.service.IWmsCheckTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 复核任务服务实现
 */
@Service
public class WmsCheckTaskServiceImpl implements IWmsCheckTaskService {
    /** 复核任务状态：待复核 */
    private static final int CHECK_STATUS_WAITING = 1;
    /** 复核任务状态：已复核 */
    private static final int CHECK_STATUS_PASSED = 2;
    /** 复核任务状态：异常 */
    private static final int CHECK_STATUS_ABNORMAL = 3;
    /** 出库单状态：待复核 */
    private static final int ORDER_STATUS_CHECKING = 4;
    /** 出库单状态：已复核 */
    private static final int ORDER_STATUS_CHECKED = 5;

    @Autowired
    private WmsCheckTaskMapper checkTaskMapper;

    @Autowired
    private WmsOutOrderMapper outOrderMapper;

    @Override
    public WmsCheckTask getTask(Long id) {
        return checkTaskMapper.selectCheckTaskById(id);
    }

    @Override
    public List<WmsCheckTask> listTasks(WmsCheckTask query) {
        return checkTaskMapper.selectCheckTaskList(query);
    }

    @Override
    @Transactional
    public WmsCheckResult submit(String checkNo, Integer actualQty, String remark, String username) {
        WmsCheckTask task = checkTaskMapper.selectByNoForUpdate(checkNo);
        if (task == null) {
            throw new ServiceException("复核任务不存在");
        }
        if (!Integer.valueOf(CHECK_STATUS_WAITING).equals(task.getStatus())) {
            throw new ServiceException("复核任务状态不允许复核");
        }

        WmsOutOrder order = outOrderMapper.selectByNoForUpdate(task.getOrderNo());
        if (order == null) {
            throw new ServiceException("出库单不存在");
        }
        if (!Integer.valueOf(ORDER_STATUS_CHECKING).equals(order.getStatus())) {
            throw new ServiceException("订单非待复核");
        }

        boolean consistent = task.getCheckQty().equals(actualQty);
        if (!consistent && (remark == null || remark.trim().isEmpty())) {
            throw new ServiceException("数量不一致时必须填写异常说明");
        }
        int targetStatus = consistent ? CHECK_STATUS_PASSED : CHECK_STATUS_ABNORMAL;
        if (checkTaskMapper.submitCheckTask(checkNo, actualQty, username, targetStatus,
                remark, new Date()) != 1) {
            throw new ServiceException("复核提交失败");
        }

        if (consistent && outOrderMapper.updateStatus(order.getOrderNo(), ORDER_STATUS_CHECKED) != 1) {
            throw new ServiceException("出库单状态更新失败");
        }

        WmsCheckResult result = new WmsCheckResult();
        result.setCheckNo(checkNo);
        result.setStatus(targetStatus);
        result.setOrderStatus(consistent ? ORDER_STATUS_CHECKED : ORDER_STATUS_CHECKING);
        return result;
    }
}
