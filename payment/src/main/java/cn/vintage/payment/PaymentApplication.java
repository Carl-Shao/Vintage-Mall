//School of Informatics Xiamen University, GPL-3.0 license
package cn.vintage.payment;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @author Ming Qiu
 */
@SpringBootApplication(scanBasePackages = {"cn.vintage.core",
		"cn.vintage.payment"})
@MapperScan("cn.vintage.payment.mapper.generator")
@EnableFeignClients
@org.springframework.scheduling.annotation.EnableScheduling
@EnableDiscoveryClient
public class PaymentApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentApplication.class, args);
	}

}
