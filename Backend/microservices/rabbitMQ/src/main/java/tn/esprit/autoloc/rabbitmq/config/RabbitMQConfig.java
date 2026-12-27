
package tn.esprit.autoloc.rabbitmq.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;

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

    // 3. Binding between Exchange and Queue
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
}
