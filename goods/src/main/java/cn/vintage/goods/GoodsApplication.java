package cn.vintage.goods;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication(scanBasePackages = {"cn.vintage.core", "cn.vintage.goods"})
@EnableFeignClients
@EnableJpaRepositories("cn.vintage.goods.mapper.jpa")
@EnableMongoRepositories("cn.vintage.goods.mapper.mongo")
public class GoodsApplication {
    public static void main(String[] args) {
        SpringApplication.run(GoodsApplication.class, args);
    }
}
