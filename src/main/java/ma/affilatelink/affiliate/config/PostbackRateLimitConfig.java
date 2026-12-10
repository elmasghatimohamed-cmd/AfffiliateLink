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

    PostbackRateLimitConfig(ObjectProvider<PostbackRateLimiter> rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PostbackRateLimitInterceptor(rateLimiter))
                .addPathPatterns("/api/postbacks");
    }
}
