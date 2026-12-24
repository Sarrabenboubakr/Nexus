package tn.esprit.autoloc.organizationservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    public static final String QUEUE_ORG_CREATED = "organization.created";
    public static final String QUEUE_MEMBER_ADDED = "member.added";
    public static final String QUEUE_PARTNERSHIP_DELETED = "partnership.deleted";

    @Bean
    public Queue organizationCreatedQueue() {
        return new Queue(QUEUE_ORG_CREATED, true);
    }

    @Bean
    public Queue memberAddedQueue() {
        return new Queue(QUEUE_MEMBER_ADDED, true);
    }

    @Bean
    public Queue partnershipDeletedQueue() {
        return new Queue(QUEUE_PARTNERSHIP_DELETED, true);
    }
}