package com.foundercrm.security;

import com.foundercrm.common.ApiException;
import com.foundercrm.common.ApiHeaders;
import com.foundercrm.workspace.MembershipRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.UUID;

@Component
public class WorkspaceArgumentResolver implements HandlerMethodArgumentResolver {

    private final MembershipRepository membershipRepository;

    public WorkspaceArgumentResolver(MembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(WorkspaceContext.class);
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw ApiException.unauthorized("Sign in required.");
        }
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String header = request == null ? null : request.getHeader(ApiHeaders.WORKSPACE);
        UUID workspaceId;
        if (header == null || header.isBlank()) {
            workspaceId = membershipRepository.findFirstByUserIdOrderByCreatedAtAsc(user.id())
                    .orElseThrow(() -> ApiException.badRequest("Create a workspace to continue."))
                    .getWorkspaceId();
        } else {
            try {
                workspaceId = UUID.fromString(header.trim());
            } catch (IllegalArgumentException exception) {
                throw ApiException.badRequest("Workspace id is not valid.");
            }
        }
        var membership = membershipRepository.findByWorkspaceIdAndUserId(workspaceId, user.id())
                .orElseThrow(() -> ApiException.forbidden("You do not have access to this workspace."));
        return new WorkspaceContext(workspaceId, user.id(), membership.getRole());
    }
}
