package tn.esprit.autoloc.collaborationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;


@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
@Import(RabbitMQConfig.class)
public class CollaborationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CollaborationServiceApplication.class, args);
    }
}
