package cn.vintage.goods;

import cn.vintage.goods.config.MongoConfig;
import cn.vintage.goods.config.StartupRunner;
import cn.vintage.goods.service.listener.RevokeOrderConsumer;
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
 * 集成测试启动配置：启用 JPA 仓库与 Feign 接口定义，排除 RocketMQ 消费者；
 * Mongo 仓库不启用（ProductDetailPoMapper/FootprintPoMapper 由测试以 @MockBean 提供）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = {"cn.vintage.core", "cn.vintage.goods"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {GoodsApplication.class, RevokeOrderConsumer.class, MongoConfig.class, StartupRunner.class}))
@EnableJpaRepositories("cn.vintage.goods.mapper.jpa")
@EnableFeignClients
public class GoodsTestApplication {

    @Bean
    public cn.vintage.core.util.JwtHelper jwtHelper() {
        return new cn.vintage.core.util.JwtHelper();
    }

    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .driverClassName("org.h2.Driver")
                .url("jdbc:h2:mem:vintage_goods;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("")
                .build();
    }
}
