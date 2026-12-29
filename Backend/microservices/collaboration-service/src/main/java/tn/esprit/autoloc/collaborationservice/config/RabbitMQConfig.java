package tn.esprit.autoloc.collaborationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "nexus.exchange";

    // 1. File d'attente pour les nouvelles discussions
    public static final String QUEUE_DISCUSSION_CREATED = "collaboration.discussion.created.queue";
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
    public Queue taskCompletedQueue() {
        return new Queue(QUEUE_TASK_COMPLETED);
    }

    // --- Liaisons (Bindings) avec l'Exchange ---
    @Bean
    public Binding discussionBinding(Queue discussionCreatedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(discussionCreatedQueue).to(exchange).with("discussion.created");
    }

    @Bean
    public Binding taskBinding(Queue taskCompletedQueue, TopicExchange exchange) {
        return BindingBuilder.bind(taskCompletedQueue).to(exchange).with("task.completed");
    }

    // Permet de convertir automatiquement nos objets Java en JSON pour RabbitMQ
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}