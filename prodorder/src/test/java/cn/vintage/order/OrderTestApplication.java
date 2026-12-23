package cn.vintage.order;

import cn.vintage.order.service.listener.OrderTimeoutConsumer;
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
 * 集成测试启动配置：排除 RocketMQ 消费者与主启动类，调度不启用（OrderTaskDispatcher 由单元测试覆盖）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = {"cn.vintage.core", "cn.vintage.order"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {OrderApplication.class, OrderTimeoutConsumer.class}))
@EnableJpaRepositories("cn.vintage.order.mapper.jpa")
@EnableFeignClients
public class OrderTestApplication {

    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .driverClassName("org.h2.Driver")
                .url("jdbc:h2:mem:vintage_order;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("")
                .build();
    }
}
