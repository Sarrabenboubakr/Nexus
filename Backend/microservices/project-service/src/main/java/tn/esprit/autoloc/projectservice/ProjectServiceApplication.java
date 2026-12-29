package tn.esprit.autoloc.projectservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;
@EnableFeignClients
@SpringBootApplication
@Import(RabbitMQConfig.class)
public class ProjectServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProjectServiceApplication.class, args);
    }

}

