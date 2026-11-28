package com.ruoyi.wms.service.support;

import com.ruoyi.common.utils.uuid.IdUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * WMS业务单号生成器
 */
public final class WmsNoGenerator {

    private WmsNoGenerator() {
    }

    /**
     * 按前缀、当前时间和随机串生成大写业务单号
     *
     * @param prefix 业务单号前缀
     * @return 不超过32字符的大写业务单号
     */
    public static String next(String prefix) {
        String date = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        return (prefix + date + IdUtils.fastSimpleUUID().substring(0, 10)).toUpperCase(Locale.ROOT);
    }
}
