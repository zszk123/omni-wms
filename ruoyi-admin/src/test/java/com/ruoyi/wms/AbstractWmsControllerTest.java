package com.ruoyi.wms;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.PageUtils;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.framework.web.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class AbstractWmsControllerTest {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean(name = "ss")
    protected PermissionService permissionService;

    @MockitoBean
    protected RedisCache redisCache;

    @MockitoBean
    protected TokenService tokenService;

    @AfterEach
    void clearPaginationContext() {
        PageUtils.clearPage();
    }

    protected void assertAllowed(EndpointCase testCase) throws Exception {
        when(permissionService.hasPermi(testCase.permission())).thenReturn(true);

        mockMvc.perform(testCase.request())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        boolean invoked = mockingDetails(testCase.service()).getInvocations().stream()
                .anyMatch(invocation -> invocation.getMethod().getName().equals(testCase.serviceMethod()));
        assertTrue(invoked, () -> "未调用预期的Service方法: " + testCase.serviceMethod());
    }

    protected void assertDenied(EndpointCase testCase) throws Exception {
        when(permissionService.hasPermi(testCase.permission())).thenReturn(false);

        mockMvc.perform(testCase.request())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(403));

        verifyNoInteractions(testCase.service());
    }

    protected static RequestPostProcessor loginUser() {
        SysUser user = new SysUser();
        user.setUserName("wms-test");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(100L);
        loginUser.setUser(user);
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of());
        return authentication(authentication);
    }

    protected record EndpointCase(
            String name,
            RequestBuilder request,
            String permission,
            Object service,
            String serviceMethod
    ) {
        @Override
        public String toString() {
            return name;
        }
    }
}
