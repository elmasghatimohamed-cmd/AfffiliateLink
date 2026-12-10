package ma.affilatelink.affiliate.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.util.PostbackRateLimiter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

@RequiredArgsConstructor
class PostbackRateLimitInterceptor implements HandlerInterceptor {

    private final ObjectProvider<PostbackRateLimiter> rateLimiter;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            rateLimiter.ifAvailable(limiter -> limiter.check(Long.valueOf(authentication.getName())));
        }
        return true;
    }
}
