package tn.esprit.autoloc.organizationservice.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "nexus.exchange";

    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Les messages sont envoyes en JSON
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}