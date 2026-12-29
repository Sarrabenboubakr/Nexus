
package tn.esprit.autoloc.rabbitmq.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;

@Configuration(proxyBeanMethods = false)
public class RabbitMQConfig {

    // 1. Main Exchange
    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(
                RabbitMQConstants.EXCHANGE_NAME,
                true,
                false
        );
    }

    // 2. Test Queue
    @Bean
    public Queue testQueue() {
        return QueueBuilder
                .durable(RabbitMQConstants.TEST_QUEUE)
                .build();
    }

    // 3. Binding between Exchange and Test Queue
    @Bean
    public Binding testBinding(
            Queue testQueue,
            TopicExchange nexusExchange
    ) {
        return BindingBuilder
                .bind(testQueue)
                .to(nexusExchange)
                .with(RabbitMQConstants.TEST_ROUTING_KEY);
    }

    // 4. Collaboration Queue for project.created events
    @Bean
    public Queue collaborationProjectCreatedQueue() {
        return QueueBuilder
                .durable(RabbitMQConstants.COLLABORATION_PROJECT_CREATED_QUEUE)
                .build();
    }

    // 5. Binding between Exchange and Collaboration Queue
    @Bean
    public Binding collaborationProjectCreatedBinding(
            Queue collaborationProjectCreatedQueue,
            TopicExchange nexusExchange
    ) {
        return BindingBuilder
                .bind(collaborationProjectCreatedQueue)
                .to(nexusExchange)
                .with(RabbitMQConstants.PROJECT_CREATED);
    }

    // 6. Notification Queue for project.closed (status DONE) events
    @Bean
    public Queue notificationProjectClosedQueue() {
        return QueueBuilder
                .durable(RabbitMQConstants.NOTIFICATION_PROJECT_CLOSED_QUEUE)
                .build();
    }

    // 7. Binding between Exchange and Notification Project Closed Queue
    @Bean
    public Binding notificationProjectClosedBinding(
            Queue notificationProjectClosedQueue,
            TopicExchange nexusExchange
    ) {
        return BindingBuilder
                .bind(notificationProjectClosedQueue)
                .to(nexusExchange)
                .with(RabbitMQConstants.PROJECT_CLOSED);
    }

    // 8. JSON message converter for NexusEvent and service event serialization/deserialization
    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new JacksonJsonMessageConverter(
                "tn.esprit.autoloc.rabbitmq.event",
                "tn.esprit.autoloc.collaborationservice.event",
                "tn.esprit.autoloc.notificationservice.event",
                "tn.esprit.autoloc.auditservice.messaging"
        );
    }
}
