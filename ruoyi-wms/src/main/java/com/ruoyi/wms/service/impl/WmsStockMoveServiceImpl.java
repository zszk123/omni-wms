package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsStockMove;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsStockMoveCommand;
import com.ruoyi.wms.domain.dto.WmsStockMoveCreateRequest;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsStockMoveMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.IWmsStockMoveService;
import com.ruoyi.wms.service.IWmsStockService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 移库服务实现
 */
@Service
public class WmsStockMoveServiceImpl implements IWmsStockMoveService {
    /** 基础资料启用状态 */
    private static final int STATUS_ENABLED = 1;

    @Autowired
    private WmsStockMoveMapper stockMoveMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Autowired
    private WmsItemMapper itemMapper;

    @Autowired
    private WmsLocationMapper locationMapper;

    @Autowired
    private IWmsStockService stockService;

    @Override
    @Transactional
    public String createMove(WmsStockMoveCreateRequest request, String username) {
        WmsWarehouse warehouse = warehouseMapper.selectWarehouseById(request.getWarehouseId());
        if (warehouse == null || !Integer.valueOf(STATUS_ENABLED).equals(warehouse.getStatus())) {
            throw new ServiceException("仓库不存在或已停用");
        }
        WmsItem item = itemMapper.selectItemById(request.getItemId());
        if (item == null || !Integer.valueOf(STATUS_ENABLED).equals(item.getStatus())) {
            throw new ServiceException("SKU不存在或已停用");
        }
        WmsLocation fromLocation = checkLocation(request.getFromLocation(), "原库位");
        WmsLocation toLocation = checkLocation(request.getToLocation(), "目标库位");
        if (!warehouse.getId().equals(fromLocation.getWarehouseId())
                || !warehouse.getId().equals(toLocation.getWarehouseId())) {
            throw new ServiceException("原库位和目标库位必须属于该仓库");
        }
        if (fromLocation.getLocationCode().equals(toLocation.getLocationCode())) {
            throw new ServiceException("原库位和目标库位不能相同");
        }

        // 批次号统一归一为空串，库存记录与移库记录保持一致
        String batchNo = request.getBatchNo() == null ? "" : request.getBatchNo();
        String moveNo = WmsNoGenerator.next("YK");
        WmsStockMoveCommand command = new WmsStockMoveCommand();
        command.setWarehouseId(warehouse.getId());
        command.setItemId(request.getItemId());
        command.setBatchNo(batchNo);
        command.setFromLocation(fromLocation.getLocationCode());
        command.setToLocation(toLocation.getLocationCode());
        command.setQty(request.getQty());
        command.setBizNo(moveNo);
        command.setOperator(username);
        // 先完成库存与流水变更，任一环节失败则移库记录一并回滚
        stockService.move(command);

        WmsStockMove stockMove = new WmsStockMove();
        stockMove.setMoveNo(moveNo);
        stockMove.setWarehouseId(warehouse.getId());
        stockMove.setItemId(request.getItemId());
        stockMove.setBatchNo(batchNo);
        stockMove.setFromLocation(fromLocation.getLocationCode());
        stockMove.setToLocation(toLocation.getLocationCode());
        stockMove.setMoveQty(request.getQty());
        stockMove.setMoveUser(username);
        stockMove.setMoveTime(new Date());
        if (stockMoveMapper.insertStockMove(stockMove) != 1) {
            throw new ServiceException("移库记录保存失败");
        }
        return moveNo;
    }

    @Override
    public WmsStockMove getMove(Long id) {
        return stockMoveMapper.selectStockMoveById(id);
    }

    @Override
    public List<WmsStockMove> listMoves(WmsStockMove query) {
        return stockMoveMapper.selectStockMoveList(query);
    }

    /** 查询启用中的库位，不存在或已停用时按库位名称抛出异常 */
    private WmsLocation checkLocation(String locationCode, String locationName) {
        WmsLocation location = locationMapper.selectEnabledByCode(locationCode);
        if (location == null) {
            throw new ServiceException(locationName + "不存在或已停用");
        }
        return location;
    }
}
