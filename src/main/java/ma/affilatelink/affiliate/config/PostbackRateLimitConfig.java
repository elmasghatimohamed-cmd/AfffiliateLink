package ma.affilatelink.affiliate.config;

import ma.affilatelink.affiliate.util.PostbackRateLimiter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(PostbackRateLimitProperties.class)
class PostbackRateLimitConfig implements WebMvcConfigurer {

    private final ObjectProvider<PostbackRateLimiter> rateLimiter;

    private final ObjectProvider<ma.affilatelink.affiliate.metrics.AffiliateMetrics> metrics;

    PostbackRateLimitConfig(ObjectProvider<PostbackRateLimiter> rateLimiter,
                            ObjectProvider<ma.affilatelink.affiliate.metrics.AffiliateMetrics> metrics) {
        this.rateLimiter = rateLimiter;
        this.metrics = metrics;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PostbackRateLimitInterceptor(rateLimiter, metrics))
                .addPathPatterns("/api/postbacks");
    }
}
