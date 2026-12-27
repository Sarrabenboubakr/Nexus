package tn.esprit.autoloc.auditservice.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.esprit.autoloc.auditservice.entities.AuditEvent;
import tn.esprit.autoloc.auditservice.repositories.AuditEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.ZoneId;

@Configuration
public class OrganizationListener {

    private static final String QUEUE = "audit.organization.queue";

    private final AuditEventRepository repository;
    private final JsonMapper jsonMapper;

    public OrganizationListener(AuditEventRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    @Bean
    public Declarables organizationBindings() {
        TopicExchange exchange = new TopicExchange("nexus.exchange", true, false);
        Queue queue = new Queue(QUEUE, true);
        Binding organizations = BindingBuilder.bind(queue).to(exchange).with("organization.*");
        Binding partnerships = BindingBuilder.bind(queue).to(exchange).with("partnership.*");
        Binding members = BindingBuilder.bind(queue).to(exchange).with("member.removed");
        return new Declarables(exchange, queue, organizations, partnerships, members);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @RabbitListener(queues = QUEUE)
    public void receive(OrganizationMessage message) {
        String entity = message.type().split("\\.")[0];

        AuditEvent event = AuditEvent.builder()
                .id(message.eventId().toString())
                .eventType(message.type())
                .sourceService("organization-service")
                .organizationId(String.valueOf(message.data().get("organizationId")))
                .entityType(entity)
                .entityId(String.valueOf(message.data().get(entity + "Id")))
                .eventData(jsonMapper.writeValueAsString(message.data()))
                .occurredAt(message.occurredAt().atZone(ZoneId.systemDefault()).toInstant())
                .build();
        repository.save(event);
    }
}