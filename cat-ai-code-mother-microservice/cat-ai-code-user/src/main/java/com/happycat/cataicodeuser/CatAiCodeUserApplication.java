package com.happycat.cataicodeuser;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@MapperScan("com.happycat.cataicodeuser.mapper")
@ComponentScan("com.happycat")
public class CatAiCodeUserApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatAiCodeUserApplication.class, args);
    }
}
