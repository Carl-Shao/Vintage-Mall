package cn.vintage.payment;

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
 * 集成测试启动配置：注册与生产相同的 core/payment 组件与 MyBatis Mapper，
 * 但不启用调度与服务发现（OrderSettlement 的定时对账在测试中不跑）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = {"cn.vintage.core", "cn.vintage.payment"},
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = PaymentApplication.class))
@MapperScan("cn.vintage.payment.mapper.generator")
@EnableFeignClients
public class PaymentTestApplication {

    // 显式 H2 数据源：避开主配置的 Druid 类型与其自动配置条件
    @Bean
    public DataSource dataSource() {
        return DataSourceBuilder.create()
                .driverClassName("org.h2.Driver")
                .url("jdbc:h2:mem:vintage_payment;MODE=MySQL;DB_CLOSE_DELAY=-1")
                .username("sa")
                .password("")
                .build();
    }
}
