package tn.esprit.autoloc.collaborationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "nexus.exchange";

    // 1. File d'attente pour les nouvelles discussions
    public static final String QUEUE_DISCUSSION_CREATED = "collaboration.discussion.created.queue";
    // 2. File d'attente pour les mentions
    public static final String QUEUE_MENTION_NOTIFIED = "collaboration.mention.notified.queue";
    // 3. File d'attente pour écouter les tâches terminées (venant du Task Service)
    public static final String QUEUE_TASK_COMPLETED = "collaboration.task.completed.queue";

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE);
    }

    // --- Déclaration des Queues ---
    @Bean
    public Queue discussionCreatedQueue() {
        return new Queue(QUEUE_DISCUSSION_CREATED);
    }

    @Bean
    public Queue mentionNotifiedQueue() {
        return new Queue(QUEUE_MENTION_NOTIFIED);
    }

    @Bean
    public Queue taskCompletedQueue() {
        return new Queue(QUEUE_TASK_COMPLETED);
    }

    // --- Liaisons (Bindings) avec l'Exchange ---
    @Bean
    public Binding discussionBinding(Queue discussionCreatedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(discussionCreatedQueue).to(exchange).with("discussion.created");
    }

    @Bean
    public Binding mentionBinding(Queue mentionNotifiedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(mentionNotifiedQueue).to(exchange).with("message.mentioned");
    }

    @Bean
    public Binding taskBinding(Queue taskCompletedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(taskCompletedQueue).to(exchange).with("task.completed");
    }

    // Permet de convertir automatiquement nos objets Java en JSON pour RabbitMQ
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}