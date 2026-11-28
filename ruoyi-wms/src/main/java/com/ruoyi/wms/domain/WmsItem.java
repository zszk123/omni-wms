package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 商品SKU对象 wms_item
 */
public class WmsItem extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String itemCode;
    private String itemName;
    private String styleCode;
    private String color;
    private String size;
    private String barcode;
    private Integer batchManaged;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @NotBlank(message = "SKU编码不能为空")
    @Size(max = 48, message = "SKU编码不能超过48个字符")
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 128, message = "商品名称不能超过128个字符")
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    @NotBlank(message = "款号不能为空")
    @Size(max = 32, message = "款号不能超过32个字符")
    public String getStyleCode() { return styleCode; }
    public void setStyleCode(String styleCode) { this.styleCode = styleCode; }

    @NotBlank(message = "颜色不能为空")
    @Size(max = 32, message = "颜色不能超过32个字符")
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    @NotBlank(message = "尺码不能为空")
    @Size(max = 16, message = "尺码不能超过16个字符")
    public String getSize() { return size; }
    public void setSize(String size) { this.size = size; }

    @Size(max = 64, message = "条码不能超过64个字符")
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }

    @Min(value = 0, message = "批次管理标记只能为0或1")
    @Max(value = 1, message = "批次管理标记只能为0或1")
    public Integer getBatchManaged() { return batchManaged; }
    public void setBatchManaged(Integer batchManaged) { this.batchManaged = batchManaged; }

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
