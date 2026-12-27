package tn.esprit.autoloc.rabbitmq.constants;


public final class RabbitMQConstants {

    // Exchange principal
    public static final String EXCHANGE_NAME = "nexus.exchange";

    // Queue utilisée uniquement pour tester RabbitMQ
    public static final String TEST_QUEUE = "nexus.test.queue";

    // Routing key utilisée uniquement pour tester RabbitMQ
    public static final String TEST_ROUTING_KEY = "nexus.test";

    // Empêche l'instanciation de cette classe
    private RabbitMQConstants() {
    }
}