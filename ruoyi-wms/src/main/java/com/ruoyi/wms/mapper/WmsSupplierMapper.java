package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsSupplier;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 供应商数据层
 */
public interface WmsSupplierMapper {
    WmsSupplier selectSupplierById(Long id);
    List<WmsSupplier> selectSupplierList(WmsSupplier supplier);
    int insertSupplier(WmsSupplier supplier);
    int updateSupplier(WmsSupplier supplier);
    int deleteSupplierById(Long id);
    int deleteSupplierByIds(Long[] ids);
    int countSupplierCode(@Param("supplierCode") String supplierCode, @Param("excludeId") Long excludeId);
}
