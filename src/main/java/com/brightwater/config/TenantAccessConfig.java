package com.brightwater.config;


import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** One deployment serves one tenant; only that tenant's users may call the API. */
@Configuration
public class TenantAccessConfig implements WebMvcConfigurer {

    private final List<String> allowedUsers;

    TenantAccessConfig(@Value("${app.tenant.users}") List<String> allowedUsers) {
        this.allowedUsers = allowedUsers;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                                     Object handler) throws Exception {
                var user = request.getUserPrincipal();
                boolean allowed = user != null
                        && allowedUsers.stream().anyMatch(user.getName()::equalsIgnoreCase);
                if (!allowed) response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return allowed;
            }
        }).addPathPatterns("/api/**");
    }
}
