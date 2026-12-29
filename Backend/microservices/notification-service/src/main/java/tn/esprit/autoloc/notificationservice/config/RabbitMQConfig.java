package tn.esprit.autoloc.notificationservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    public static final String EXCHANGE_NAME = "nexus.exchange";
    public static final String TASK_DEADLINE_REMINDER_QUEUE = "notification.task.deadline.reminder.queue";
    public static final String TASK_DEADLINE_REMINDER_ROUTING_KEY = "task.deadline.reminder";

    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue taskDeadlineReminderQueue() {
        return QueueBuilder.durable(TASK_DEADLINE_REMINDER_QUEUE).build();
    }

    @Bean
    public Binding taskDeadlineReminderBinding(Queue taskDeadlineReminderQueue,
                                               TopicExchange nexusExchange) {
        return BindingBuilder
                .bind(taskDeadlineReminderQueue)
                .to(nexusExchange)
                .with(TASK_DEADLINE_REMINDER_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }

    @Bean
    public ApplicationRunner initializeRabbitTopology(AmqpAdmin amqpAdmin) {
        return args -> {
            try {
                amqpAdmin.initialize();
                log.info("Topologie RabbitMQ initialisée : exchange={}, queue={}, routingKey={}",
                        EXCHANGE_NAME, TASK_DEADLINE_REMINDER_QUEUE, TASK_DEADLINE_REMINDER_ROUTING_KEY);
            } catch (Exception ex) {
                log.warn("Impossible d'initialiser la topologie RabbitMQ au démarrage (broker indisponible ?) : {}",
                        ex.getMessage());
            }
        };
    }
}
