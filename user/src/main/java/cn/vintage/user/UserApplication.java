package cn.vintage.user;

import cn.vintage.core.jpa.SelectiveUpdateJpaRepositoryImpl;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

/**
 * 扫描 core 与本模块; JPA Repository 用 core 的选择性更新实现
 * (repositoryBaseClass 无 yaml 属性, 只能在注解中指定)。
 */
@SpringBootApplication(scanBasePackages = {"cn.vintage.core",
        "cn.vintage.user"})
@EnableJpaRepositories(basePackages = "cn.vintage.user.mapper", repositoryBaseClass = SelectiveUpdateJpaRepositoryImpl.class)
@EnableMongoRepositories(basePackages = "cn.vintage.user.mapper")
@EnableFeignClients
@EnableDiscoveryClient
public class UserApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}
