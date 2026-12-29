package tn.esprit.autoloc.notificationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;

@SpringBootApplication
@Import(RabbitMQConfig.class)
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}