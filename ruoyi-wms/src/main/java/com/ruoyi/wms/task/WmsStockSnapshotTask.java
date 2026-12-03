package com.ruoyi.wms.task;

import com.ruoyi.wms.service.IWmsStockSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 库存快照定时任务执行器
 */
@Component("wmsStockSnapshotTask")
public class WmsStockSnapshotTask {
    @Autowired
    private IWmsStockSnapshotService stockSnapshotService;

    /**
     * 生成当天库存快照，供Quartz通过wmsStockSnapshotTask.dailySnapshot()调用
     */
    public void dailySnapshot() {
        stockSnapshotService.generateSnapshot(LocalDate.now());
    }
}
