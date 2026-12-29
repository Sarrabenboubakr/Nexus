package tn.esprit.autoloc.notificationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationRabbitConfig {

    public static final String EXCHANGE = "nexus.exchange";
    public static final String QUEUE_DISCUSSION = "notification.discussion.created.queue";
    public static final String QUEUE_MENTION = "notification.mention.queue";

    @Bean
    public TopicExchange nexusExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue discussionQueue() {
        return new Queue(QUEUE_DISCUSSION, true);
    }

    @Bean
    public Queue mentionQueue() {
        return new Queue(QUEUE_MENTION, true);
    }

    @Bean
    public Binding discussionBinding(Queue discussionQueue, TopicExchange nexusExchange) {
        return BindingBuilder.bind(discussionQueue).to(nexusExchange).with("discussion.created");
    }

    @Bean
    public Binding mentionBinding(Queue mentionQueue, TopicExchange nexusExchange) {
        return BindingBuilder.bind(mentionQueue).to(nexusExchange).with("message.mentioned");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}