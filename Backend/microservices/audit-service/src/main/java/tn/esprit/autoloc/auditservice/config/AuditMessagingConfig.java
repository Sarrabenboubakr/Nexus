package tn.esprit.autoloc.auditservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuditMessagingConfig {

    public static final String JOURNAL_QUEUE = "audit.journal.queue";

    @Bean
    public Queue journalQueue() {
        return QueueBuilder.durable(JOURNAL_QUEUE).build();
    }

    @Bean
    public Binding journalBinding(Queue journalQueue, TopicExchange nexusExchange) {
        return BindingBuilder.bind(journalQueue).to(nexusExchange).with("project.created");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
    public static final String DOSSIER_QUEUE = "audit.dossier.queue";

    @Bean
    public Queue dossierQueue() {
        return QueueBuilder.durable(DOSSIER_QUEUE).build();
    }

    @Bean
    public Binding dossierBinding(Queue dossierQueue, TopicExchange nexusExchange) {
        return BindingBuilder.bind(dossierQueue).to(nexusExchange).with("dossier.requested");
    }
}