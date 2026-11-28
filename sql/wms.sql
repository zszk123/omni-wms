-- ============================================================
-- WMS 仓储管理系统（服装电商仓）建表 SQL
-- 数据库：MySQL 8.0.16+（使用了生成列和 CHECK 约束）
-- 编号规范：主数据编码唯一；单据号 前缀+日期+流水
-- 时间规则：
--   create_time / update_time 由数据库自动写入，代码不要传
--   receive_time / finish_time / check_time / ship_time 等业务时间由代码在动作发生时写入
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 一、主数据层
-- ============================================================

-- 1.1 仓库表
DROP TABLE IF EXISTS `wms_warehouse`;
CREATE TABLE `wms_warehouse` (
                                 `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `warehouse_code` VARCHAR(16)  NOT NULL                COMMENT '仓库编码，如 WH01',
                                 `warehouse_name` VARCHAR(64)  NOT NULL                COMMENT '仓库名称',
                                 `address`        VARCHAR(255) DEFAULT NULL            COMMENT '仓库地址',
                                 `manager`        VARCHAR(32)  DEFAULT NULL            COMMENT '负责人',
                                 `phone`          VARCHAR(20)  DEFAULT NULL            COMMENT '联系电话',
                                 `status`         TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
                                 `remark`         VARCHAR(255) DEFAULT NULL            COMMENT '备注',
                                 `create_by`      VARCHAR(64)  DEFAULT NULL            COMMENT '创建人',
                                 `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                 `update_by`      VARCHAR(64)  DEFAULT NULL            COMMENT '更新人',
                                 `update_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 `del_flag`       CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_warehouse_code` (`warehouse_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库表';

-- 1.2 库区表
DROP TABLE IF EXISTS `wms_zone`;
CREATE TABLE `wms_zone` (
                            `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                            `zone_code`    VARCHAR(16)  NOT NULL                COMMENT '库区编码，如 WH01-A',
                            `zone_name`    VARCHAR(64)  NOT NULL                COMMENT '库区名称',
                            `warehouse_id` BIGINT       NOT NULL                COMMENT '所属仓库ID',
                            `zone_type`    TINYINT      NOT NULL DEFAULT 1      COMMENT '库区类型 1存储 2拣选 3暂存 4退货',
                            `status`       TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
                            `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            `del_flag`     CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_zone_code` (`zone_code`),
                            KEY `idx_zone_warehouse` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库区表';

-- 1.3 库位表
DROP TABLE IF EXISTS `wms_location`;
CREATE TABLE `wms_location` (
                                `id`            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                `location_code` VARCHAR(32)   NOT NULL                COMMENT '库位编码，如 WH01-A-003：末段第1位为层(0下层/1上层)，后2位为序号',
                                `warehouse_id`  BIGINT        NOT NULL                COMMENT '所属仓库ID',
                                `zone_id`       BIGINT        NOT NULL                COMMENT '所属库区ID',
                                `max_volume`    DECIMAL(12,3) DEFAULT NULL            COMMENT '最大体积(m³)',
                                `max_weight`    DECIMAL(12,3) DEFAULT NULL            COMMENT '最大承重(kg)',
                                `occupied_flag` TINYINT       NOT NULL DEFAULT 0      COMMENT '占用标记 0空闲 1占用',
                                `status`        TINYINT       NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
                                `create_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                `update_time`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                `del_flag`      CHAR(1)       NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_location_code` (`location_code`),
                                KEY `idx_wh_zone_status` (`warehouse_id`, `zone_id`, `status`),
                                KEY `idx_location_zone` (`zone_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库位表';

-- 1.4 商品SKU表
DROP TABLE IF EXISTS `wms_item`;
CREATE TABLE `wms_item` (
                            `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                            `item_code`     VARCHAR(48)  NOT NULL                COMMENT 'SKU编码，款号-颜色-尺码，如 A001-BLK-M',
                            `item_name`     VARCHAR(128) NOT NULL                COMMENT '商品名称',
                            `style_code`    VARCHAR(32)  NOT NULL                COMMENT '款号',
                            `color`         VARCHAR(32)  NOT NULL                COMMENT '颜色',
                            `size`          VARCHAR(16)  NOT NULL                COMMENT '尺码，如 S/M/L/XL',
                            `barcode`       VARCHAR(64)  DEFAULT NULL            COMMENT '条码（一个SKU一个）',
                            `batch_managed` TINYINT      NOT NULL DEFAULT 0      COMMENT '是否区分批次/缸号 0否 1是',
                            `status`        TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
                            `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                            `del_flag`      CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_item_code` (`item_code`),
                            UNIQUE KEY `uk_item_sku` (`style_code`, `color`, `size`),
                            UNIQUE KEY `uk_item_barcode` (`barcode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品SKU表';

-- 1.5 供应商表
DROP TABLE IF EXISTS `wms_supplier`;
CREATE TABLE `wms_supplier` (
                                `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                `supplier_code` VARCHAR(32)  NOT NULL                COMMENT '供应商编码',
                                `supplier_name` VARCHAR(128) NOT NULL                COMMENT '供应商名称',
                                `contact`       VARCHAR(32)  DEFAULT NULL            COMMENT '联系人',
                                `phone`         VARCHAR(20)  DEFAULT NULL            COMMENT '联系电话',
                                `address`       VARCHAR(255) DEFAULT NULL            COMMENT '地址',
                                `status`        TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1启用 0停用',
                                `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                `del_flag`      CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_supplier_code` (`supplier_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商表';

-- ============================================================
-- 二、入库层
-- ============================================================

-- 2.1 到货预约表（主）
DROP TABLE IF EXISTS `wms_asn`;
CREATE TABLE `wms_asn` (
                           `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                           `asn_no`        VARCHAR(32) NOT NULL                COMMENT '预约单号，如 YY202611260001',
                           `supplier_id`   BIGINT      DEFAULT NULL            COMMENT '供应商ID',
                           `warehouse_id`  BIGINT      NOT NULL                COMMENT '仓库ID',
                           `expect_arrive` DATETIME    DEFAULT NULL            COMMENT '预计到货时间',
                           `status`        TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待收货 2已收货 3已取消',
                           `create_by`     VARCHAR(64) DEFAULT NULL            COMMENT '创建人',
                           `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                           `update_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                           `del_flag`      CHAR(1)     NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                           PRIMARY KEY (`id`),
                           UNIQUE KEY `uk_asn_no` (`asn_no`),
                           KEY `idx_asn_warehouse` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='到货预约表';

-- 2.2 到货预约明细（子）
DROP TABLE IF EXISTS `wms_asn_detail`;
CREATE TABLE `wms_asn_detail` (
                                  `id`         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                  `asn_no`     VARCHAR(32) NOT NULL                COMMENT '关联预约单号',
                                  `item_id`    BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                  `expect_qty` INT         NOT NULL DEFAULT 0      COMMENT '预期数量',
                                  `batch_no`   VARCHAR(32) DEFAULT NULL            COMMENT '批次号（缸号）',
                                  PRIMARY KEY (`id`),
                                  KEY `idx_asn_detail_no` (`asn_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='到货预约明细表';

-- 2.3 收货单表（主）
DROP TABLE IF EXISTS `wms_receive`;
CREATE TABLE `wms_receive` (
                               `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                               `receive_no`   VARCHAR(32) NOT NULL                COMMENT '收货单号，如 SH202611260001',
                               `asn_no`       VARCHAR(32) DEFAULT NULL            COMMENT '关联预约单号',
                               `supplier_id`  BIGINT      DEFAULT NULL            COMMENT '供应商ID',
                               `warehouse_id` BIGINT      NOT NULL                COMMENT '仓库ID',
                               `receive_time` DATETIME    DEFAULT NULL            COMMENT '收货时间',
                               `total_qty`    INT         NOT NULL DEFAULT 0      COMMENT '实收总数量',
                               `status`       TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待质检 2已质检 3已完成',
                               `create_by`    VARCHAR(64) DEFAULT NULL            COMMENT '创建人',
                               `create_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                               `update_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                               `del_flag`     CHAR(1)     NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                               PRIMARY KEY (`id`),
                               UNIQUE KEY `uk_receive_no` (`receive_no`),
                               KEY `idx_receive_asn` (`asn_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货单表';

-- 2.4 收货明细（子）
DROP TABLE IF EXISTS `wms_receive_detail`;
CREATE TABLE `wms_receive_detail` (
                                      `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                      `receive_no`   VARCHAR(32)  NOT NULL                COMMENT '关联收货单号',
                                      `item_id`      BIGINT       NOT NULL                COMMENT '物料ID(SKU)',
                                      `batch_no`     VARCHAR(32)  DEFAULT NULL            COMMENT '批次号（缸号）',
                                      `expect_qty`   INT          NOT NULL DEFAULT 0      COMMENT '预期数量',
                                      `received_qty` INT          NOT NULL DEFAULT 0      COMMENT '实收数量',
                                      `diff_qty`     INT GENERATED ALWAYS AS (`received_qty` - `expect_qty`) STORED COMMENT '差异数量，负为少收（自动计算）',
                                      `diff_reason`  VARCHAR(255) DEFAULT NULL            COMMENT '差异原因',
                                      PRIMARY KEY (`id`),
                                      KEY `idx_receive_detail_no` (`receive_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货明细表';

-- 2.5 质检记录表
DROP TABLE IF EXISTS `wms_qc_record`;
CREATE TABLE `wms_qc_record` (
                                 `id`              BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `qc_no`           VARCHAR(32) NOT NULL                COMMENT '质检单号',
                                 `receive_no`      VARCHAR(32) NOT NULL                COMMENT '关联收货单号',
                                 `item_id`         BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                 `batch_no`        VARCHAR(32) DEFAULT NULL            COMMENT '批次号（缸号）',
                                 `qc_qty`          INT         NOT NULL DEFAULT 0      COMMENT '送检数量',
                                 `qualified_qty`   INT         NOT NULL DEFAULT 0      COMMENT '合格数量',
                                 `unqualified_qty` INT         NOT NULL DEFAULT 0      COMMENT '不合格数量',
                                 `handle_type`     TINYINT     DEFAULT NULL            COMMENT '不合格处理 1退货 3报废',
                                 `qc_user`         VARCHAR(64) DEFAULT NULL            COMMENT '质检人',
                                 `qc_time`         DATETIME    DEFAULT NULL            COMMENT '质检时间',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_qc_no` (`qc_no`),
                                 KEY `idx_qc_receive` (`receive_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质检记录表';

-- 2.6 上架任务表
DROP TABLE IF EXISTS `wms_putaway_task`;
CREATE TABLE `wms_putaway_task` (
                                    `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                    `task_no`       VARCHAR(32) NOT NULL                COMMENT '上架单号，如 SJ202611260001',
                                    `source_type`   TINYINT     NOT NULL                COMMENT '来源 1采购收货 2退货',
                                    `source_no`     VARCHAR(32) NOT NULL                COMMENT '来源单号(收货单号/退货单号)',
                                    `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                    `batch_no`      VARCHAR(32) DEFAULT NULL            COMMENT '批次号（缸号）',
                                    `qty`           INT         NOT NULL DEFAULT 0      COMMENT '上架数量',
                                    `recommend_loc` VARCHAR(32) DEFAULT NULL            COMMENT '推荐库位',
                                    `actual_loc`    VARCHAR(32) DEFAULT NULL            COMMENT '实际库位',
                                    `assign_user`   VARCHAR(64) DEFAULT NULL            COMMENT '指派作业人',
                                    `status`        TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待上架 2上架中 3已上架',
                                    `finish_time`   DATETIME    DEFAULT NULL            COMMENT '完成时间',
                                    PRIMARY KEY (`id`),
                                    UNIQUE KEY `uk_putaway_no` (`task_no`),
                                    KEY `idx_putaway_source` (`source_type`, `source_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='上架任务表';

-- 2.7 退货入库表（一行一个退回的SKU）
DROP TABLE IF EXISTS `wms_return_in`;
CREATE TABLE `wms_return_in` (
                                 `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `return_no`     VARCHAR(32)  NOT NULL                COMMENT '退货入库单号，如 TH202611260001',
                                 `tracking_no`   VARCHAR(64)  DEFAULT NULL            COMMENT '退货快递运单号（同一包裹多行共用）',
                                 `warehouse_id`  BIGINT       NOT NULL                COMMENT '仓库ID',
                                 `source_order`  VARCHAR(32)  DEFAULT NULL            COMMENT '原出库单号',
                                 `item_id`       BIGINT       NOT NULL                COMMENT '物料ID(SKU)',
                                 `batch_no`      VARCHAR(32)  DEFAULT NULL            COMMENT '批次号（缸号）',
                                 `qty`           INT          NOT NULL DEFAULT 1      COMMENT '退货数量',
                                 `grade`         TINYINT      DEFAULT NULL            COMMENT '等级 1可再售 2报损（验货后填写）',
                                 `return_reason` VARCHAR(255) DEFAULT NULL            COMMENT '退货原因',
                                 `remark`        VARCHAR(255) DEFAULT NULL            COMMENT '验货备注，如污渍/破损/缺吊牌',
                                 `status`        TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1待验货 2已验货 3已完成',
                                 `create_by`     VARCHAR(64)  DEFAULT NULL            COMMENT '签收人',
                                 `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '签收时间',
                                 `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_return_no` (`return_no`),
                                 KEY `idx_return_tracking` (`tracking_no`),
                                 KEY `idx_return_source_order` (`source_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退货入库表';

-- ============================================================
-- 三、出库层
-- ============================================================

-- 3.1 出库单表（主）
DROP TABLE IF EXISTS `wms_out_order`;
CREATE TABLE `wms_out_order` (
                                 `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `order_no`         VARCHAR(32)  NOT NULL                COMMENT '出库单号，如 CK202611260001',
                                 `ext_order_no`     VARCHAR(64)  DEFAULT NULL            COMMENT '平台订单号',
                                 `warehouse_id`     BIGINT       NOT NULL                COMMENT '仓库ID',
                                 `receiver_name`    VARCHAR(32)  NOT NULL                COMMENT '收件人',
                                 `receiver_phone`   VARCHAR(20)  NOT NULL                COMMENT '收件电话',
                                 `receiver_address` VARCHAR(255) NOT NULL                COMMENT '收件地址',
                                 `priority`         INT          NOT NULL DEFAULT 0      COMMENT '优先级，数字大的优先',
                                 `expect_ship_date` DATE         DEFAULT NULL            COMMENT '预计发货日期',
                                 `status`           TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1待分配 2已分配 3拣货中 4待复核 5已复核 6已发货 7已取消',
                                 `shortage_flag`    TINYINT      NOT NULL DEFAULT 0      COMMENT '缺货标记 0正常 1缺货',
                                 `create_by`        VARCHAR(64)  DEFAULT NULL            COMMENT '创建人',
                                 `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                 `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                 `del_flag`         CHAR(1)      NOT NULL DEFAULT '0'    COMMENT '删除标志 0存在 2删除',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_out_order_no` (`order_no`),
                                 KEY `idx_out_order_ext` (`ext_order_no`),
                                 KEY `idx_out_order_status` (`warehouse_id`, `status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出库单表';

-- 3.2 出库明细（子）
DROP TABLE IF EXISTS `wms_out_order_detail`;
CREATE TABLE `wms_out_order_detail` (
                                        `id`        BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                        `order_no`  VARCHAR(32) NOT NULL                COMMENT '关联出库单号',
                                        `item_id`   BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                        `batch_no`  VARCHAR(32) DEFAULT NULL            COMMENT '批次号（指定缸号时填，一般留空）',
                                        `order_qty` INT         NOT NULL DEFAULT 1      COMMENT '订单数量',
                                        PRIMARY KEY (`id`),
                                        KEY `idx_out_detail_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出库明细表';

-- 3.3 波次表
DROP TABLE IF EXISTS `wms_wave`;
CREATE TABLE `wms_wave` (
                            `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                            `wave_no`      VARCHAR(32) NOT NULL                COMMENT '波次号',
                            `warehouse_id` BIGINT      NOT NULL                COMMENT '仓库ID',
                            `status`       TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待拣货 2拣货中 3已完成',
                            `create_by`    VARCHAR(64) DEFAULT NULL            COMMENT '创建人',
                            `create_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_wave_no` (`wave_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='波次表';

-- 3.4 拣货任务表（同时是库存分配记录）
DROP TABLE IF EXISTS `wms_pick_task`;
CREATE TABLE `wms_pick_task` (
                                 `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `task_no`       VARCHAR(32) NOT NULL                COMMENT '拣货单号，如 JH202611260001',
                                 `wave_no`       VARCHAR(32) DEFAULT NULL            COMMENT '关联波次号（分配时为空，生成波次后回填）',
                                 `order_no`      VARCHAR(32) NOT NULL                COMMENT '关联出库单号',
                                 `detail_id`     BIGINT      NOT NULL                COMMENT '关联出库明细ID',
                                 `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                 `batch_no`      VARCHAR(32) DEFAULT NULL            COMMENT '批次号（缸号）',
                                 `location_code` VARCHAR(32) NOT NULL                COMMENT '拣货库位',
                                 `pick_qty`      INT         NOT NULL DEFAULT 0      COMMENT '应拣数量（也是锁定的库存数量）',
                                 `picked_qty`    INT         NOT NULL DEFAULT 0      COMMENT '实拣数量',
                                 `pick_user`     VARCHAR(64) DEFAULT NULL            COMMENT '拣货人',
                                 `sort_no`       INT         NOT NULL DEFAULT 0      COMMENT '路径排序',
                                 `status`        TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待拣 2拣货中 3已完成 4已取消',
                                 `finish_time`   DATETIME    DEFAULT NULL            COMMENT '完成时间',
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_pick_no` (`task_no`),
                                 KEY `idx_pick_wave` (`wave_no`),
                                 KEY `idx_pick_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拣货任务表';

-- 3.5 复核任务表
DROP TABLE IF EXISTS `wms_check_task`;
CREATE TABLE `wms_check_task` (
                                  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                  `check_no`   VARCHAR(32)  NOT NULL                COMMENT '复核单号，如 FH202611260001',
                                  `order_no`   VARCHAR(32)  NOT NULL                COMMENT '关联出库单号',
                                  `check_qty`  INT          NOT NULL DEFAULT 0      COMMENT '应复核数量',
                                  `actual_qty` INT          NOT NULL DEFAULT 0      COMMENT '实复核数量',
                                  `check_user` VARCHAR(64)  DEFAULT NULL            COMMENT '复核人',
                                  `status`     TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1待复核 2已复核 3异常',
                                  `remark`     VARCHAR(255) DEFAULT NULL            COMMENT '异常说明，如缺件/拣错尺码/有污渍',
                                  `check_time` DATETIME     DEFAULT NULL            COMMENT '复核时间',
                                  PRIMARY KEY (`id`),
                                  UNIQUE KEY `uk_check_no` (`check_no`),
                                  KEY `idx_check_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='复核任务表';

-- 3.6 发运表（一行一个包裹）
DROP TABLE IF EXISTS `wms_ship`;
CREATE TABLE `wms_ship` (
                            `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                            `ship_no`     VARCHAR(32)  NOT NULL                COMMENT '发运单号，如 FY202611260001',
                            `order_no`    VARCHAR(32)  NOT NULL                COMMENT '关联出库单号（一单多包裹时多行共用）',
                            `carrier`     VARCHAR(64)  DEFAULT NULL            COMMENT '快递公司',
                            `tracking_no` VARCHAR(64)  NOT NULL                COMMENT '快递运单号',
                            `weight`      DECIMAL(8,3) DEFAULT NULL            COMMENT '包裹重量(kg)',
                            `ship_time`   DATETIME     DEFAULT NULL            COMMENT '发货时间',
                            PRIMARY KEY (`id`),
                            UNIQUE KEY `uk_ship_no` (`ship_no`),
                            UNIQUE KEY `uk_ship_tracking` (`tracking_no`),
                            KEY `idx_ship_order` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发运表';

-- ============================================================
-- 四、库存层（核心）
-- ============================================================

-- 4.1 库存表
DROP TABLE IF EXISTS `wms_stock`;
CREATE TABLE `wms_stock` (
                             `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                             `warehouse_id`  BIGINT      NOT NULL                COMMENT '仓库ID',
                             `location_code` VARCHAR(32) NOT NULL                COMMENT '库位编码',
                             `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                             `batch_no`      VARCHAR(32) NOT NULL DEFAULT ''     COMMENT '批次号，无批次为空串',
                             `qty`           INT         NOT NULL DEFAULT 0      COMMENT '库存数量（含已锁定）',
                             `locked_qty`    INT         NOT NULL DEFAULT 0      COMMENT '锁定数量（已分配给订单、尚未发货）',
                             `available_qty` INT GENERATED ALWAYS AS (`qty` - `locked_qty`) STORED COMMENT '可用数量（自动计算）',
                             `stock_status`  TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1正常 2冻结',
                             `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                             `update_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_stock` (`warehouse_id`, `location_code`, `item_id`, `batch_no`),
                             KEY `idx_stock_item` (`item_id`, `warehouse_id`),
                             CONSTRAINT `chk_stock_qty` CHECK (`qty` >= 0 AND `locked_qty` >= 0 AND `locked_qty` <= `qty`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表';

-- 4.2 库存流水表
DROP TABLE IF EXISTS `wms_stock_log`;
CREATE TABLE `wms_stock_log` (
                                 `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                 `warehouse_id`  BIGINT      NOT NULL                COMMENT '仓库ID',
                                 `location_code` VARCHAR(32) NOT NULL                COMMENT '库位编码',
                                 `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                 `batch_no`      VARCHAR(32) NOT NULL DEFAULT ''     COMMENT '批次号',
                                 `change_type`   TINYINT     NOT NULL                COMMENT '类型 1上架入库 2发货出库 3移库转出 4移库转入 5盘盈 6盘亏',
                                 `change_qty`    INT         NOT NULL                COMMENT '变更数量（入为正、出为负）',
                                 `before_qty`    INT         NOT NULL                COMMENT '变更前库存数量',
                                 `after_qty`     INT         NOT NULL                COMMENT '变更后库存数量',
                                 `biz_no`        VARCHAR(32) NOT NULL                COMMENT '关联业务单号（上架单/出库单/移库单/盘点单）',
                                 `create_by`     VARCHAR(64) DEFAULT NULL            COMMENT '操作人',
                                 `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
                                 PRIMARY KEY (`id`),
                                 KEY `idx_log_biz` (`biz_no`),
                                 KEY `idx_log_item_time` (`item_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存流水表';

-- 4.3 库存快照表
DROP TABLE IF EXISTS `wms_stock_snapshot`;
CREATE TABLE `wms_stock_snapshot` (
                                      `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                      `snapshot_date` DATE        NOT NULL                COMMENT '快照日期',
                                      `warehouse_id`  BIGINT      NOT NULL                COMMENT '仓库ID',
                                      `location_code` VARCHAR(32) NOT NULL                COMMENT '库位编码',
                                      `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                      `batch_no`      VARCHAR(32) NOT NULL DEFAULT ''     COMMENT '批次号',
                                      `qty`           INT         NOT NULL DEFAULT 0      COMMENT '当日库存数量',
                                      `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_snapshot` (`snapshot_date`, `warehouse_id`, `location_code`, `item_id`, `batch_no`),
                                      KEY `idx_snapshot_item` (`item_id`, `snapshot_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存快照表';

-- 4.4 移库记录表
DROP TABLE IF EXISTS `wms_stock_move`;
CREATE TABLE `wms_stock_move` (
                                  `id`            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                  `move_no`       VARCHAR(32) NOT NULL                COMMENT '移库单号',
                                  `warehouse_id`  BIGINT      NOT NULL                COMMENT '仓库ID',
                                  `item_id`       BIGINT      NOT NULL                COMMENT '物料ID(SKU)',
                                  `batch_no`      VARCHAR(32) NOT NULL DEFAULT ''     COMMENT '批次号',
                                  `from_location` VARCHAR(32) NOT NULL                COMMENT '原库位',
                                  `to_location`   VARCHAR(32) NOT NULL                COMMENT '目标库位',
                                  `move_qty`      INT         NOT NULL                COMMENT '移库数量',
                                  `move_user`     VARCHAR(64) DEFAULT NULL            COMMENT '操作人',
                                  `move_time`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '移库时间',
                                  PRIMARY KEY (`id`),
                                  UNIQUE KEY `uk_move_no` (`move_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='移库记录表';

-- ============================================================
-- 五、盘点层
-- ============================================================

-- 5.1 盘点计划表（主）
DROP TABLE IF EXISTS `wms_inventory_plan`;
CREATE TABLE `wms_inventory_plan` (
                                      `id`           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                      `plan_no`      VARCHAR(32) NOT NULL                COMMENT '盘点单号，如 PD202611260001',
                                      `warehouse_id` BIGINT      NOT NULL                COMMENT '仓库ID',
                                      `plan_type`    TINYINT     NOT NULL DEFAULT 1      COMMENT '类型 1全盘 2按范围盘',
                                      `blind_flag`   TINYINT     NOT NULL DEFAULT 0      COMMENT '0明盘 1盲盘（盲盘不向盘点员显示账面数量）',
                                      `scope_prefix` VARCHAR(32) DEFAULT NULL            COMMENT '盘点范围：库位编码前缀，如 WH01-A；全盘为空',
                                      `status`       TINYINT     NOT NULL DEFAULT 1      COMMENT '状态 1待开始 2盘点中 3已完成 4已取消',
                                      `create_by`    VARCHAR(64) DEFAULT NULL            COMMENT '创建人',
                                      `create_time`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                      `finish_time`  DATETIME    DEFAULT NULL            COMMENT '完成时间',
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_plan_no` (`plan_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点计划表';

-- 5.2 盘点明细（子，同时承担差异处理）
DROP TABLE IF EXISTS `wms_inventory_detail`;
CREATE TABLE `wms_inventory_detail` (
                                        `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                        `plan_no`        VARCHAR(32)  NOT NULL                COMMENT '关联盘点单号',
                                        `location_code`  VARCHAR(32)  NOT NULL                COMMENT '库位编码',
                                        `item_id`        BIGINT       NOT NULL                COMMENT '物料ID(SKU)',
                                        `batch_no`       VARCHAR(32)  NOT NULL DEFAULT ''     COMMENT '批次号',
                                        `book_qty`       INT          NOT NULL DEFAULT 0      COMMENT '账面数量（开始盘点时的快照）',
                                        `actual_qty`     INT          DEFAULT NULL            COMMENT '实盘数量，NULL表示尚未盘点',
                                        `diff_qty`       INT GENERATED ALWAYS AS (`actual_qty` - `book_qty`) STORED COMMENT '差异数量，正为盘盈、负为盘亏（自动计算）',
                                        `inventory_user` VARCHAR(64)  DEFAULT NULL            COMMENT '盘点人',
                                        `inventory_time` DATETIME     DEFAULT NULL            COMMENT '盘点时间',
                                        `reason`         VARCHAR(255) DEFAULT NULL            COMMENT '差异原因',
                                        `handler`        VARCHAR(64)  DEFAULT NULL            COMMENT '差异处理人',
                                        `handle_time`    DATETIME     DEFAULT NULL            COMMENT '差异处理时间',
                                        `status`         TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1待盘 2已盘 3已调整库存',
                                        PRIMARY KEY (`id`),
                                        UNIQUE KEY `uk_inv_detail` (`plan_no`, `location_code`, `item_id`, `batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点明细表';

-- ============================================================
-- 六、初始化示例数据（用于联调测试）
-- ============================================================

INSERT INTO `wms_warehouse` (`warehouse_code`, `warehouse_name`) VALUES
    ('WH01', '一号仓库');

INSERT INTO `wms_zone` (`zone_code`, `zone_name`, `warehouse_id`, `zone_type`) VALUES
                                                                                   ('WH01-A', '存储区', 1, 1),
                                                                                   ('WH01-B', '拣选区', 1, 2),
                                                                                   ('WH01-C', '收货暂存区', 1, 3);

INSERT INTO `wms_location` (`location_code`, `warehouse_id`, `zone_id`) VALUES
                                                                            ('WH01-A-001', 1, 1),
                                                                            ('WH01-A-002', 1, 1),
                                                                            ('WH01-A-101', 1, 1),
                                                                            ('WH01-B-001', 1, 2);

INSERT INTO `wms_item` (`item_code`, `item_name`, `style_code`, `color`, `size`, `barcode`) VALUES
                                                                                                ('A001-BLK-M', '基础款T恤 黑 M', 'A001', 'BLK', 'M', '6900000000011'),
                                                                                                ('A001-BLK-L', '基础款T恤 黑 L', 'A001', 'BLK', 'L', '6900000000012'),
                                                                                                ('A001-WHT-M', '基础款T恤 白 M', 'A001', 'WHT', 'M', '6900000000013');

INSERT INTO `wms_supplier` (`supplier_code`, `supplier_name`) VALUES
    ('SP001', '示例服装厂');

SET FOREIGN_KEY_CHECKS = 1;