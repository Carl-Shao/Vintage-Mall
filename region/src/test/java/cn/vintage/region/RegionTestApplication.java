package cn.vintage.region;

import cn.vintage.core.jpa.SelectiveUpdateJpaRepositoryImpl;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * 集成测试启动配置：只启用 JPA 基础设施，不注册地区服务（Nacos/Redis 等外部依赖由测试以 MockBean 替代）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = "cn.vintage.region",
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = RegionApplication.class))
@EnableJpaRepositories(value = "cn.vintage.core.jpa",
        repositoryBaseClass = SelectiveUpdateJpaRepositoryImpl.class, basePackages = "cn.vintage.region.mapper")
public class RegionTestApplication {
}
