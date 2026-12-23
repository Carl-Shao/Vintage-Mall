package cn.vintage.user;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import javax.sql.DataSource;

/**
 * 集成测试启动配置：启用 JPA 与 Feign 接口定义，不启用 Mongo 仓库
 * （MessagePoMapper 由测试以 @MockBean 提供）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = {"cn.vintage.core", "cn.vintage.user"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = UserApplication.class))
@EnableJpaRepositories(basePackages = "cn.vintage.user.mapper.jpa")
@EnableFeignClients
public class UserTestApplication {

    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .driverClassName("org.h2.Driver")
                .url("jdbc:h2:mem:vintage_user;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("")
                .build();
    }
}
