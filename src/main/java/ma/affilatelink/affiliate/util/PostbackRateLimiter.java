package ma.affilatelink.affiliate.util;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import lombok.RequiredArgsConstructor;
import ma.affilatelink.affiliate.config.PostbackRateLimitProperties;
import ma.affilatelink.common.exceptions.RateLimitExceededException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class PostbackRateLimiter {

    private final PostbackRateLimitProperties properties;
    private final ConcurrentMap<Long, Bucket> buckets = new ConcurrentHashMap<>();

    public void check(Long advertiserId) {
        Bucket bucket = buckets.computeIfAbsent(advertiserId, id -> newBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            long seconds = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1);
            throw new RateLimitExceededException(seconds);
        }
    }

    private Bucket newBucket() {
        int limit = properties.requestsPerMinute();
        return Bucket.builder()
                .addLimit(l -> l.capacity(limit).refillGreedy(limit, Duration.ofMinutes(1)))
                .build();
    }
}
