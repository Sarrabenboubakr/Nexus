package tn.esprit.autoloc.auditservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "nexus.exchange";
    public static final String TASK_STATUS_CHANGED_QUEUE = "audit.task.status.changed.queue";
    public static final String TASK_STATUS_CHANGED_ROUTING_KEY = "task.status.changed";

    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue taskStatusChangedQueue() {
        return QueueBuilder.durable(TASK_STATUS_CHANGED_QUEUE).build();
    }

    @Bean
    public Binding taskStatusChangedBinding(Queue taskStatusChangedQueue,
                                            TopicExchange nexusExchange) {
        return BindingBuilder
                .bind(taskStatusChangedQueue)
                .to(nexusExchange)
                .with(TASK_STATUS_CHANGED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter messageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        converter.setAlwaysConvertToInferredType(true);
        return converter;
    }
}
