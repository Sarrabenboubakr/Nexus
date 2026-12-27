package tn.esprit.autoloc.projectservice.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "project.exchange";
    public static final String ROUTING_KEY_CREATED = "project.created";
    public static final String ROUTING_KEY_COMPLETED = "project.completed";
    public static final String NOTIFICATION_COMPLETED_QUEUE = "notification.project.completed.queue";

    @Bean
    public TopicExchange projectExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationProjectCompletedQueue() {
        return new Queue(NOTIFICATION_COMPLETED_QUEUE, true);
    }

    @Bean
    public Binding notificationProjectCompletedBinding(
            Queue notificationProjectCompletedQueue,
            TopicExchange projectExchange) {
        return BindingBuilder.bind(notificationProjectCompletedQueue)
                .to(projectExchange)
                .with(ROUTING_KEY_COMPLETED);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        return template;
    }

    @Bean
    public ApplicationRunner rabbitTopologyInitializer(AmqpAdmin amqpAdmin) {
        return args -> {
            try {
                amqpAdmin.initialize();
            } catch (Exception ex) {
                log.warn("RabbitMQ topology could not be initialized on startup: {}", ex.getMessage());
            }
        };
    }
}
