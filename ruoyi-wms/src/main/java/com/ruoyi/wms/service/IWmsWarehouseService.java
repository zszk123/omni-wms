package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.vo.WmsWarehouseTreeVo;
import java.util.List;

public interface IWmsWarehouseService {
    WmsWarehouse selectWarehouseById(Long id);
    List<WmsWarehouse> selectWarehouseList(WmsWarehouse warehouse);
    List<WmsWarehouseTreeVo> selectWarehouseTree();
    int insertWarehouse(WmsWarehouse warehouse);
    int updateWarehouse(WmsWarehouse warehouse);
    int deleteWarehouseById(Long id);
    int deleteWarehouseByIds(Long[] ids);
}
