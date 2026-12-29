package tn.esprit.autoloc.auditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;

@SpringBootApplication
@EnableFeignClients
@Import(RabbitMQConfig.class)
public class AuditServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }

}