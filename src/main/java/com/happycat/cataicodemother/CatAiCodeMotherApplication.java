package com.happycat.cataicodemother;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.happycat.cataicodemother.mapper")
public class CatAiCodeMotherApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatAiCodeMotherApplication.class, args);
    }

}
