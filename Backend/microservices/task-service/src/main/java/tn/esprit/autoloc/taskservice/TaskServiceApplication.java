package tn.esprit.autoloc.taskservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;

@SpringBootApplication
@Import(RabbitMQConfig.class)
public class TaskServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaskServiceApplication.class, args);
    }

}
