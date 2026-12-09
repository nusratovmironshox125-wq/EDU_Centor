package uz.educentor.insight.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import uz.educentor.insight.dashboard.dto.AdminDashboard;
import uz.educentor.insight.dashboard.dto.TeacherDashboard;
import uz.educentor.insight.dashboard.service.impl.DashboardCache;
import uz.educentor.insight.stats.dto.StudentStats;

import java.time.Duration;

/**
 * Redis cache of dashboards, one typed JSON cache per dashboard. The cache is only a speed-up: when Redis is down
 * or not installed (a local run without Docker), dashboards are built from the database on every request and the
 * Redis error is only logged.
 */
@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    @Override
    public CacheErrorHandler errorHandler() {
        return tolerantErrorHandler();
    }

    /** Logs a cache failure (one line, no stack trace) and lets the call go on without the cache. */
    public static CacheErrorHandler tolerantErrorHandler() {
        return new LoggingCacheErrorHandler(LogFactory.getLog(CacheConfig.class), false);
    }

    @Bean
    RedisCacheManagerBuilderCustomizer dashboardCaches(ObjectMapper objectMapper, InsightProperties properties) {
        Duration ttl = properties.dashboardCacheTtl();
        return builder -> builder
                .withCacheConfiguration(DashboardCache.ADMIN, typed(objectMapper, AdminDashboard.class, ttl))
                .withCacheConfiguration(DashboardCache.TEACHER, typed(objectMapper, TeacherDashboard.class, ttl))
                .withCacheConfiguration(DashboardCache.STUDENT, typed(objectMapper, StudentStats.class, ttl))
                .withCacheConfiguration(DashboardCache.PARENT, typed(objectMapper, StudentStats.class, ttl));
    }

    private static RedisCacheConfiguration typed(ObjectMapper objectMapper, Class<?> type, Duration ttl) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .prefixCacheNameWith("insight:")
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new Jackson2JsonRedisSerializer<>(objectMapper, type)));
    }
}
