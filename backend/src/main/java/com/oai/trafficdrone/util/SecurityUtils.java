package com.oai.trafficdrone.util;

import com.oai.trafficdrone.common.exception.BusinessException;
import com.oai.trafficdrone.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException("未登录或登录状态失效");
        }
        return loginUser;
    }

    public static Long getCurrentUserId() {
        return getLoginUser().getId();
    }
}
