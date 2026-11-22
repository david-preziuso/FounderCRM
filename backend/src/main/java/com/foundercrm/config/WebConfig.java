package com.foundercrm.config;

import com.foundercrm.security.WorkspaceArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final WorkspaceArgumentResolver workspaceArgumentResolver;

    public WebConfig(WorkspaceArgumentResolver workspaceArgumentResolver) {
        this.workspaceArgumentResolver = workspaceArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(workspaceArgumentResolver);
    }
}
