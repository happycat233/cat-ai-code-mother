package com.happycat.cataicodemother.generator;

import cn.hutool.core.lang.Dict;
import cn.hutool.setting.yaml.YamlUtil;
import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.util.Map;

public class Codegen {
    private static final String[] TABLES_NAME = {"chat_history"};

    public static void main(String[] args) {
        // 读取公共数据源配置
        Dict dict = YamlUtil.loadByPath("application.yaml");
        Map<String, Object> datasourceConfig = dict.getByPath("spring.datasource");
        String url = String.valueOf(datasourceConfig.get("url"));
        String username = String.valueOf(datasourceConfig.get("username"));
        // 密码在本地配置中（application-local.yaml 已加入 .gitignore，避免泄漏）
        Dict localDict = YamlUtil.loadByPath("application-local.yaml");
        Map<String, Object> localDatasource = localDict == null ? null : localDict.getByPath("spring.datasource");
        if (localDatasource == null || localDatasource.get("password") == null) {
            throw new IllegalStateException(
                    "未找到数据库密码，请将 application-local.yaml.example 复制为 application-local.yaml 并填入密码");
        }
        String password = String.valueOf(localDatasource.get("password"));
        //配置数据源
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        //创建配置内容，两种风格都可以。
        GlobalConfig globalConfig = createGlobalConfig();

        //通过 datasource 和 globalConfig 创建代码生成器
        Generator generator = new Generator(dataSource, globalConfig);

        //生成代码
        generator.generate();
    }

    public static GlobalConfig createGlobalConfig() {
        //创建配置内容
        GlobalConfig globalConfig = new GlobalConfig();

        //设置根包
        globalConfig.getPackageConfig()
                .setBasePackage("com.happycat.cataicodemother.genresult");

        //设置表前缀和只生成哪些表，setGenerateTable 未配置时，生成所有表
        globalConfig.getStrategyConfig()
                .setGenerateTable(TABLES_NAME)
                .setLogicDeleteColumn("isDelete");

        //设置生成 entity 并启用 Lombok
        globalConfig.enableEntity()
                .setWithLombok(true)
                .setJdkVersion(21);

        //设置生成 mapper
        globalConfig.enableMapper();
        globalConfig.enableMapperXml();

        //设置生成 service
        globalConfig.enableService();
        globalConfig.enableServiceImpl();

        //设置生成 controller
        globalConfig.enableController();

        //设置生成 Javadoc
        globalConfig.getJavadocConfig()
                .setAuthor("<a href=\"https://github.com/happycat233\">程序员happycat</a>")
                .setSince("");

        return globalConfig;
    }
}
