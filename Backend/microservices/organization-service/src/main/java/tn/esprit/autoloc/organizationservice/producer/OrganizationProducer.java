package tn.esprit.autoloc.organizationservice.producer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.autoloc.organizationservice.config.RabbitMQConfig;

@Service
public class OrganizationProducer {
    private final RabbitTemplate rabbitTemplate;

    public OrganizationProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendOrganizationCreatedMessage(String organizationName) {
        String message = "Nouvelle organisation créée : " + organizationName;
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_ORG_CREATED, message);
        System.out.println("Message envoyé à RabbitMQ : " + message);
    }

    public void sendMemberAddedMessage(String memberName, String organizationName) {
        String message = "Nouveau membre ajouté : " + memberName + " à l'organisation " + organizationName;
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_MEMBER_ADDED, message);
        System.out.println("Message envoyé à RabbitMQ : " + message);
    }

    public void sendPartnershipDeletedMessage(String partnershipId) {
        String message = "Partenariat supprimé : " + partnershipId;
        rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_PARTNERSHIP_DELETED, message);
        System.out.println("Message envoyé à RabbitMQ : " + message);
    }
}