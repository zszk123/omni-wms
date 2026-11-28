package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 仓库对象 wms_warehouse */
public class WmsWarehouse extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String warehouseCode;
    private String warehouseName;
    private String address;
    private String manager;
    private String phone;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @NotBlank(message = "仓库编码不能为空")
    @Size(max = 16, message = "仓库编码不能超过16个字符")
    public String getWarehouseCode() { return warehouseCode; }
    public void setWarehouseCode(String warehouseCode) { this.warehouseCode = warehouseCode; }

    @NotBlank(message = "仓库名称不能为空")
    @Size(max = 64, message = "仓库名称不能超过64个字符")
    public String getWarehouseName() { return warehouseName; }
    public void setWarehouseName(String warehouseName) { this.warehouseName = warehouseName; }

    @Size(max = 255, message = "仓库地址不能超过255个字符")
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    @Size(max = 32, message = "负责人不能超过32个字符")
    public String getManager() { return manager; }
    public void setManager(String manager) { this.manager = manager; }

    @Size(max = 20, message = "联系电话不能超过20个字符")
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
