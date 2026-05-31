package com.happycat.cataicodemother.core.io;

import com.happycat.cataicodemother.model.enums.CodeGenTypeEnum;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

/**
 * @author 吴昊
 * @version 1.0
 */
class ProjectCodeReaderTest {

    @Test
    void resolveRootDir() {
        Path path =
                ProjectCodeReader.resolveRootDir(1L, CodeGenTypeEnum.MULTI_FILE);
        System.out.println(path);
    }

    @Test
    void readOne() {
        String s = ProjectCodeReader.readOne("index.html", 417247507874103296L, CodeGenTypeEnum.HTML);
        System.out.println(s);
    }

    @Test
    void readAllFormatted() {
        String s = ProjectCodeReader.readAllFormatted(412784815562055680L, CodeGenTypeEnum.MULTI_FILE);
        System.out.println(s);
    }
}