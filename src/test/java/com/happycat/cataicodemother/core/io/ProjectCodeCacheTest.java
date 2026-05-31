package com.happycat.cataicodemother.core.io;

import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * @author 吴昊
 * @version 1.0
 */
@SpringBootTest
class ProjectCodeCacheTest {
    @Resource
    private ProjectCodeCache projectCodeCache;

    @Test
    void loadOrFetch() {
        String loadOrFetch = projectCodeCache.loadOrFetch(412784815562055680L, CodeGenTypeEnum.MULTI_FILE);
        System.out.println(loadOrFetch);
    }

    @Test
    void invalidate() {
        projectCodeCache.invalidate(412784815562055680L);
    }
}