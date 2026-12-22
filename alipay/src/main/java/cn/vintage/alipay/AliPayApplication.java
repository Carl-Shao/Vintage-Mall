package cn.vintage.alipay;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = {"cn.vintage.core", "cn.vintage.alipay"})
@EnableConfigurationProperties
@MapperScan("cn.vintage.alipay.mapper")
@EnableFeignClients(basePackages = "cn.vintage.alipay.microservice")
public class AliPayApplication {

    public static void main(String[] args) {
        SpringApplication.run(AliPayApplication.class, args);
    }

}

