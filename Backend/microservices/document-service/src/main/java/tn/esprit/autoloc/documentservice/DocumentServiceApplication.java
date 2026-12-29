package tn.esprit.autoloc.documentservice;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.cloud.openfeign.EnableFeignClients;
import tn.esprit.autoloc.rabbitmq.config.RabbitMQConfig;

@SpringBootApplication
@EnableFeignClients
@Import(RabbitMQConfig.class)
@OpenAPIDefinition(info = @Info(
        title = "Document Service API",
        version = "1.0",
        description = "API de gestion des documents"))
public class DocumentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocumentServiceApplication.class, args);
    }

}
