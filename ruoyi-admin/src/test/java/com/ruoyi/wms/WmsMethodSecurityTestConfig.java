package com.ruoyi.wms;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@TestConfiguration(proxyBeanMethods = false)
@EnableMethodSecurity(prePostEnabled = true)
class WmsMethodSecurityTestConfig {
}
