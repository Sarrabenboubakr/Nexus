package tn.esprit.autoloc.rabbitmq.constants;


public final class RabbitMQConstants {

    // Exchange principal
    public static final String EXCHANGE_NAME = "nexus.exchange";

    // Queue utilisée uniquement pour tester RabbitMQ
    public static final String TEST_QUEUE = "nexus.test.queue";

    // Routing key utilisée uniquement pour tester RabbitMQ
    public static final String TEST_ROUTING_KEY = "nexus.test";

    // Routing keys pour les événements projet
    public static final String PROJECT_CREATED = "project.created";
    public static final String PROJECT_CLOSED = "project.closed";

    // Routing keys pour les événements tâche / échéance
    public static final String TASK_DEADLINE_NEAR = "task.deadline.near";
    public static final String TASK_OVERDUE = "task.overdue";

    // Queues par microservice
    public static final String COLLABORATION_PROJECT_CREATED_QUEUE = "collaboration.project.created.queue";
    public static final String NOTIFICATION_TASK_DEADLINE_QUEUE = "notification.task.deadline.queue";
    public static final String NOTIFICATION_PROJECT_CLOSED_QUEUE = "notification.project.closed.queue";

    // Empêche l'instanciation de cette classe
    private RabbitMQConstants() {
    }
}