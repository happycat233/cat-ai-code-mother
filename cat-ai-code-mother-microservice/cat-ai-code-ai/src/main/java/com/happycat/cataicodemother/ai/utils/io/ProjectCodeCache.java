package com.happycat.cataicodemother.ai.utils.io;

import cn.hutool.core.util.StrUtil;
import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 项目代码热缓存：缓存 HTML / MULTI_FILE 类型当前已生成的全量代码。
 * <p>
 * 解决"历史记忆压缩后丢失旧代码 → 全量可视化修改时 AI 无法基于真实代码改"的问题：
 * 调用方在每轮对话前从这里取一份"权威代码"，注入给 AI；缓存未命中则回源磁盘。
 * <p>
 * 缓存策略（Cache-Aside）：
 * <ul>
 *   <li>{@link #loadOrFetch}：先 Redis、未命中回源 {@link ProjectCodeReader#readAllFormatted}，并回写带 TTL；</li>
 *   <li>{@link #invalidate}：AI 重新生成 / 异常时主动失效，保证下一轮读到最新磁盘内容。</li>
 * </ul>
 * 仅支持 {@link CodeGenTypeEnum#HTML} 和 {@link CodeGenTypeEnum#MULTI_FILE}；
 * 其它类型（含 VUE_PROJECT、COMPRESS）直接返回 null，不进 Redis。
 * <p>
 * Redis 故障时降级：所有异常仅打 warn，不向上抛，保证主对话流程不被缓存层阻塞。
 *
 * @author 吴昊
 * @version 1.0
 */
@Component
@Slf4j
public class ProjectCodeCache {

    /**
     * Redis Key 前缀：完整 key 形如 {@code app:cache:proj_code:1234567890}
     */
    private static final String KEY_PREFIX = "app:cache:proj_code:";

    /**
     * 缓存 TTL：30 分钟（兜底过期，正常流程靠主动失效）
     */
    private static final Duration TTL = Duration.ofMinutes(30);

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 取项目当前已生成的全量代码，先查 Redis，未命中回源磁盘并回写。
     *
     * @param appId 应用 ID
     * @param type  代码生成类型
     * @return 拼好的全量代码字符串；类型不支持 / 首次对话磁盘无内容 / Redis 与磁盘双双失败时返回 null
     */
    public String loadOrFetch(Long appId, CodeGenTypeEnum type) {
        if (appId == null || type == null) {
            return null;
        }
        if (type != CodeGenTypeEnum.HTML && type != CodeGenTypeEnum.MULTI_FILE) {
            return null;
        }
        String key = buildKey(appId);
        String cached = safeGet(key);
        if (StrUtil.isNotBlank(cached)) {
            return cached;
        }
        String fromDisk = ProjectCodeReader.readAllFormatted(appId, type);
        if (StrUtil.isBlank(fromDisk)) {
            return null;
        }
        safeSet(key, fromDisk);
        return fromDisk;
    }

    /**
     * 主动失效缓存：AI 生成完成 / 异常时调用，保证下一轮重新读取最新磁盘内容。
     *
     * @param appId 应用 ID
     */
    public void invalidate(Long appId) {
        if (appId == null) {
            return;
        }
        try {
            stringRedisTemplate.delete(buildKey(appId));
        } catch (Exception e) {
            log.warn("ProjectCodeCache.invalidate failed: appId={}, err={}", appId, e.getMessage());
        }
    }

    private String buildKey(Long appId) {
        return KEY_PREFIX + appId;
    }

    private String safeGet(String key) {
        try {
            return stringRedisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("ProjectCodeCache.safeGet failed: key={}, err={}", key, e.getMessage());
            return null;
        }
    }

    private void safeSet(String key, String value) {
        try {
            stringRedisTemplate.opsForValue().set(key, value, TTL);
        } catch (Exception e) {
            log.warn("ProjectCodeCache.safeSet failed: key={}, err={}", key, e.getMessage());
        }
    }
}
