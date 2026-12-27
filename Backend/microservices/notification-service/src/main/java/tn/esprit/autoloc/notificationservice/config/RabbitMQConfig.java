package tn.esprit.autoloc.notificationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange:project.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.queue.project-completed:notification.project.completed.queue}")
    private String queueName;

    @Value("${app.rabbitmq.routing-key.project-completed:project.completed}")
    private String routingKey;

    @Bean
    public TopicExchange projectExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue projectCompletedQueue() {
        return new Queue(queueName, true);
    }

    @Bean
    public Binding projectCompletedBinding(Queue projectCompletedQueue, TopicExchange projectExchange) {
        return BindingBuilder.bind(projectCompletedQueue).to(projectExchange).with(routingKey);
    }

    @Bean
    public MessageConverter messageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setTypePrecedence(JacksonJavaTypeMapper.TypePrecedence.INFERRED);
        return converter;
    }
}
