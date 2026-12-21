package cn.vintage.user.config;

import cn.vintage.core.util.JwtHelper;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.orm.jpa.JpaTransactionManager;

@Configuration(proxyBeanMethods = false)
public class UserBeanConfig {

    @Bean
    public JwtHelper jwtHelper() {
        return new JwtHelper();
    }

    // Mongo 事务管理器启用后，显式保留 JPA 仓库默认使用的 transactionManager。
    @Bean
    @Primary
    public JpaTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}
