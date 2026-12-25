package com.polspeak.content;

import com.polspeak.content.curriculum.application.TopicList;
import com.polspeak.content.lesson.application.LessonSnapshot;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.json.JsonMapper;

/** The caches in Redis: JSON values that expire, with statistics for the metrics. */
@Configuration(proxyBeanMethods = false)
@EnableCaching
class CacheConfiguration implements CachingConfigurer {

  private static final Logger LOG = LoggerFactory.getLogger(CacheConfiguration.class);

  @Bean
  RedisCacheManager cacheManager(
      RedisConnectionFactory redis, JsonMapper json, @Value("${polspeak.cache.ttl}") Duration ttl) {
    var defaults =
        RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(ttl)
            .disableCachingNullValues()
            .computePrefixWith(cache -> "content:" + cache + ":");
    return RedisCacheManager.builder(redis)
        .enableStatistics()
        .withCacheConfiguration("lessons", holding(defaults, json, LessonSnapshot.class))
        .withCacheConfiguration("topics", holding(defaults, json, TopicList.class))
        .disableCreateOnMissingCache()
        .build();
  }

  private static <T> RedisCacheConfiguration holding(
      RedisCacheConfiguration defaults, JsonMapper json, Class<T> type) {
    return defaults.serializeValuesWith(
        SerializationPair.fromSerializer(new JacksonJsonRedisSerializer<>(json, type)));
  }

  /** The cache only saves time: when Redis fails, the database answers. */
  @Override
  public CacheErrorHandler errorHandler() {
    return new CacheErrorHandler() {
      @Override
      public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
        log("read", e, cache);
      }

      @Override
      public void handleCachePutError(
          RuntimeException e,
          Cache cache,
          Object key,
          @org.jspecify.annotations.Nullable Object value) {
        log("write", e, cache);
      }

      @Override
      public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
        log("remove from", e, cache);
      }

      @Override
      public void handleCacheClearError(RuntimeException e, Cache cache) {
        log("clear", e, cache);
      }
    };
  }

  private static void log(String action, RuntimeException e, Cache cache) {
    LOG.warn("Cannot {} the cache {}: {}", action, cache.getName(), e.getMessage());
  }
}
