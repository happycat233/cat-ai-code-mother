package com.happycat.cataicodemother.utils;

import cn.hutool.core.lang.TypeReference;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import jakarta.annotation.Resource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Redis 缓存客户端，支持穿透保护、击穿保护与随机 TTL。
 *
 * @author 吴昊
 * @version 1.0
 */
@Component
@ConditionalOnProperty(name = "spring.data.redis.host")
public class CacheClient {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    private static final String CACHE_PREFIX = "cache:";

    private static final String LOCK_PREFIX = "lock:";

    /** 缓存未命中标记 */
    private static final Object CACHE_MISS = new Object();

    /** 空值缓存命中标记（防穿透） */
    private static final Object CACHE_NULL = new Object();

    /** 默认过期时间 10 分钟 */
    private static final long CACHE_NULL_TTL = 10L;
    private static final TimeUnit CACHE_NULL_TTL_UNIT = TimeUnit.MINUTES;

    /** 分布式锁过期时间 1 分钟 */
    private static final long LOCK_TTL_MINUTES = 1L;

    /** 抢锁失败后，重试读取缓存的次数 */
    private static final int CACHE_RETRY_TIMES = 5;

    /** 抢锁失败后，每次重试读取缓存的间隔（毫秒） */
    private static final long CACHE_RETRY_SLEEP_MS = 100L;

    /** 随机 TTL 抖动上限（秒） */
    private static final long TTL_JITTER_SECONDS = 60L;

    /**
     * 存入缓存，过期时间为基础 TTL 加随机抖动。
     *
     * @param key     缓存 key
     * @param value   缓存值，null 会存为空字符串
     * @param timeout 基础过期时间
     * @param unit    时间单位
     */
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        String jsonStr;
        if (value == null) {
            jsonStr = "";
        } else {
            jsonStr = JSONUtil.toJsonStr(value);
        }
        long ttlSeconds = randomTtlSeconds(timeout, unit);
        stringRedisTemplate.opsForValue().set(key, jsonStr, ttlSeconds, TimeUnit.SECONDS);
    }

    /**
     * 存入缓存，使用默认过期时间（10 分钟）。
     *
     * @param key   缓存 key
     * @param value 缓存值
     */
    public void set(String key, Object value) {
        set(key, value, CACHE_NULL_TTL, CACHE_NULL_TTL_UNIT);
    }

    /**
     * 缓存查询（简单类型），未命中时回源并写入缓存。
     *
     * @param id         查询标识，参与缓存 key 生成
     * @param prefix     业务前缀
     * @param returnType 返回值类型
     * @param dbFallback 回源逻辑
     * @param expire     过期时间
     * @param timeUnit   时间单位
     * @param <ID>       查询标识类型
     * @param <R>        返回值类型
     * @return 查询结果，参数非法时返回 null
     */
    public <ID, R> R queryWithPassThrough(ID id, String prefix, Class<R> returnType, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        return queryWithPassThrough(id, prefix, returnType, null, dbFallback, expire, timeUnit);
    }

    /**
     * 缓存查询（泛型类型），未命中时回源并写入缓存。
     *
     * @param id            查询标识，参与缓存 key 生成
     * @param prefix        业务前缀
     * @param typeReference 带泛型的返回值类型引用
     * @param dbFallback    回源逻辑
     * @param expire        过期时间
     * @param timeUnit      时间单位
     * @param <ID>          查询标识类型
     * @param <R>           返回值类型
     * @return 查询结果，参数非法时返回 null
     */
    public <ID, R> R queryWithPassThrough(ID id, String prefix, TypeReference<R> typeReference, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        return queryWithPassThrough(id, prefix, null, typeReference, dbFallback, expire, timeUnit);
    }

    /**
     * 缓存查询核心逻辑：先读缓存，未命中时加锁回源。
     *
     * @param id            查询标识
     * @param prefix        业务前缀
     * @param returnType    简单返回值类型，与 typeReference 二选一
     * @param typeReference 泛型返回值类型引用，与 returnType 二选一
     * @param dbFallback    回源逻辑
     * @param expire        过期时间
     * @param timeUnit      时间单位
     * @param <ID>          查询标识类型
     * @param <R>           返回值类型
     * @return 查询结果
     */
    private <ID, R> R queryWithPassThrough(ID id, String prefix, Class<R> returnType, TypeReference<R> typeReference, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        if (id == null || StrUtil.isBlank(prefix) || dbFallback == null || (returnType == null && typeReference == null)) {
            return null;
        }
        String cacheKey = buildCacheKey(id, prefix);
        Object cacheState = readCacheState(cacheKey, returnType, typeReference);
        if (cacheState == CACHE_MISS) {
            return loadWithLock(id, cacheKey, returnType, typeReference, dbFallback, expire, timeUnit);
        }
        if (cacheState == CACHE_NULL) {
            return null;
        }
        return castCacheValue(cacheState);
    }

    /**
     * 根据业务前缀与查询标识生成缓存 key。
     *
     * @param id     查询标识
     * @param prefix 业务前缀
     * @param <ID>   查询标识类型
     * @return 缓存 key
     */
    private <ID> String buildCacheKey(ID id, String prefix) {
        return CACHE_PREFIX + prefix + DigestUtil.md5Hex(JSONUtil.toJsonStr(id));
    }

    /**
     * 尝试获取分布式锁（Redis SETNX）。
     *
     * @param id  查询标识，参与锁 key 拼接
     * @param key 锁 key 前缀
     * @param <ID> 查询标识类型
     * @return 是否加锁成功
     */
    private <ID> boolean tryLock(ID id, String key) {
        Boolean lock = stringRedisTemplate.opsForValue().setIfAbsent(key + id, "1", LOCK_TTL_MINUTES, TimeUnit.MINUTES);
        return BooleanUtil.isTrue(lock);
    }

    /**
     * 释放分布式锁。
     *
     * @param id  查询标识，参与锁 key 拼接
     * @param key 锁 key 前缀
     * @param <ID> 查询标识类型
     */
    private <ID> void unLock(ID id, String key) {
        stringRedisTemplate.delete(key + id);
    }

    /**
     * 读取缓存并解析为三种状态：命中、空值命中、未命中。
     *
     * @param cacheKey      缓存 key
     * @param returnType    简单返回值类型
     * @param typeReference 泛型返回值类型引用
     * @param <R>           返回值类型
     * @return 命中时返回解析后的对象；空值命中返回 CACHE_NULL；未命中返回 CACHE_MISS
     */
    private <R> Object readCacheState(String cacheKey, Class<R> returnType, TypeReference<R> typeReference) {
        String jsonStr = stringRedisTemplate.opsForValue().get(cacheKey);
        if (StrUtil.isNotBlank(jsonStr)) {
            return parseCacheValue(jsonStr, returnType, typeReference);
        }
        if (jsonStr != null) {
            return CACHE_NULL;
        }
        return CACHE_MISS;
    }

    /**
     * 将 JSON 字符串反序列化为目标类型。
     *
     * @param jsonStr       JSON 字符串
     * @param returnType    简单返回值类型
     * @param typeReference 泛型返回值类型引用
     * @param <R>           返回值类型
     * @return 反序列化结果
     */
    private <R> R parseCacheValue(String jsonStr, Class<R> returnType, TypeReference<R> typeReference) {
        if (typeReference != null) {
            return JSONUtil.toBean(jsonStr, typeReference, false);
        }
        return JSONUtil.toBean(jsonStr, returnType);
    }

    /**
     * 将缓存命中对象转换为泛型返回值。
     *
     * @param cacheState 缓存命中对象
     * @param <R>        返回值类型
     * @return 转换后的结果
     */
    @SuppressWarnings("unchecked")
    private <R> R castCacheValue(Object cacheState) {
        return (R) cacheState;
    }

    /**
     * 缓存未命中时尝试加锁，持锁线程负责 double-check 并回源。
     *
     * @param id            查询标识
     * @param cacheKey      缓存 key
     * @param returnType    简单返回值类型
     * @param typeReference 泛型返回值类型引用
     * @param dbFallback    回源逻辑
     * @param expire        过期时间
     * @param timeUnit      时间单位
     * @param <ID>          查询标识类型
     * @param <R>           返回值类型
     * @return 查询结果
     */
    private <ID, R> R loadWithLock(ID id, String cacheKey, Class<R> returnType, TypeReference<R> typeReference, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        String lockKey = LOCK_PREFIX + cacheKey;
        if (tryLock(id, lockKey)) {
            try {
                return loadFromDbWithDoubleCheck(cacheKey, id, returnType, typeReference, dbFallback, expire, timeUnit);
            } finally {
                unLock(id, lockKey);
            }
        }
        return waitForCacheOrLoad(id, cacheKey, lockKey, returnType, typeReference, dbFallback, expire, timeUnit);
    }

    /**
     * 持锁后再次检查缓存，仍 miss 时回源并写入缓存（double-check）。
     *
     * @param cacheKey      缓存 key
     * @param id            查询标识
     * @param returnType    简单返回值类型
     * @param typeReference 泛型返回值类型引用
     * @param dbFallback    回源逻辑
     * @param expire        过期时间
     * @param timeUnit      时间单位
     * @param <ID>          查询标识类型
     * @param <R>           返回值类型
     * @return 查询结果
     */
    private <ID, R> R loadFromDbWithDoubleCheck(String cacheKey, ID id, Class<R> returnType, TypeReference<R> typeReference, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        Object cacheState = readCacheState(cacheKey, returnType, typeReference);
        if (cacheState == CACHE_NULL) {
            return null;
        }
        if (cacheState != CACHE_MISS) {
            return castCacheValue(cacheState);
        }
        R newR = dbFallback.apply(id);
        if (newR == null) {
            set(cacheKey, "", expire, timeUnit);
            return null;
        }
        set(cacheKey, newR, expire, timeUnit);
        return newR;
    }

    /**
     * 抢锁失败后等待其他线程写入缓存；超时后再次抢锁，仍失败则直接回源。
     *
     * @param id            查询标识
     * @param cacheKey      缓存 key
     * @param lockKey       锁 key 前缀
     * @param returnType    简单返回值类型
     * @param typeReference 泛型返回值类型引用
     * @param dbFallback    回源逻辑
     * @param expire        过期时间
     * @param timeUnit      时间单位
     * @param <ID>          查询标识类型
     * @param <R>           返回值类型
     * @return 查询结果
     */
    private <ID, R> R waitForCacheOrLoad(ID id, String cacheKey, String lockKey, Class<R> returnType, TypeReference<R> typeReference, Function<ID, R> dbFallback, Long expire, TimeUnit timeUnit) {
        for (int i = 0; i < CACHE_RETRY_TIMES; i++) {
            try {
                TimeUnit.MILLISECONDS.sleep(CACHE_RETRY_SLEEP_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return dbFallback.apply(id);
            }
            Object cacheState = readCacheState(cacheKey, returnType, typeReference);
            if (cacheState == CACHE_NULL) {
                return null;
            }
            if (cacheState != CACHE_MISS) {
                return castCacheValue(cacheState);
            }
        }
        if (tryLock(id, lockKey)) {
            try {
                return loadFromDbWithDoubleCheck(cacheKey, id, returnType, typeReference, dbFallback, expire, timeUnit);
            } finally {
                unLock(id, lockKey);
            }
        }
        return dbFallback.apply(id);
    }

    /**
     * 计算带随机抖动的 TTL（秒），用于错开大量 key 的过期时间。
     *
     * @param expire 基础过期时间
     * @param unit   时间单位
     * @return 实际 TTL（秒）
     */
    private long randomTtlSeconds(long expire, TimeUnit unit) {
        long baseSeconds = unit.toSeconds(expire);
        long jitterSeconds = ThreadLocalRandom.current().nextLong(0, TTL_JITTER_SECONDS + 1);
        return baseSeconds + jitterSeconds;
    }
}
