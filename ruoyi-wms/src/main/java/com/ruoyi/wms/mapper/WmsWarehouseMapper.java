package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsWarehouse;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface WmsWarehouseMapper {
    WmsWarehouse selectWarehouseById(Long id);
    List<WmsWarehouse> selectWarehouseList(WmsWarehouse warehouse);
    int insertWarehouse(WmsWarehouse warehouse);
    int updateWarehouse(WmsWarehouse warehouse);
    int deleteWarehouseById(Long id);
    int deleteWarehouseByIds(Long[] ids);
    int countWarehouseCode(@Param("warehouseCode") String warehouseCode, @Param("excludeId") Long excludeId);
}
