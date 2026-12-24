package ma.affilatelink.affiliate.config;

import lombok.extern.slf4j.Slf4j;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.common.exceptions.RateLimitExceededException;
import ma.affilatelink.affiliate.util.PostbackRateLimiter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@RequiredArgsConstructor
class PostbackRateLimitInterceptor implements HandlerInterceptor {

    private final ObjectProvider<PostbackRateLimiter> rateLimiter;
    private final ObjectProvider<ma.affilatelink.affiliate.metrics.AffiliateMetrics> metrics;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            Long advertiserId = Long.valueOf(authentication.getName());
            try {
                rateLimiter.ifAvailable(limiter -> limiter.check(advertiserId));
            } catch (RateLimitExceededException e) {
                metrics.ifAvailable(m -> m.postbackLimite());
                log.warn("Postback rate limited (advertiserId={}, retryAfter={}s)",
                        advertiserId, e.getRetryAfterSeconds());
                throw e;
            }
        }
        return true;
    }
}
