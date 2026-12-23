package cn.vintage.alipay;

import cn.vintage.alipay.service.mq.NotifyService;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

import javax.sql.DataSource;

/**
 * 集成测试启动配置：排除 RocketMQ 通知消费者，其余 alipay/core 组件正常注册。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = {"cn.vintage.core", "cn.vintage.alipay"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = {AliPayApplication.class, NotifyService.class}))
@MapperScan("cn.vintage.alipay.mapper")
@EnableFeignClients(basePackages = "cn.vintage.alipay.microservice")
public class AlipayTestApplication {

    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .driverClassName("org.h2.Driver")
                .url("jdbc:h2:mem:vintage_alipay;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("")
                .build();
    }
}
