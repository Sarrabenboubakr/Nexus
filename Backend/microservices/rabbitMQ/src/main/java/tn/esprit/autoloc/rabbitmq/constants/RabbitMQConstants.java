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
    public static final String PROJECT_DELETED = "project.deleted";
    public static final String PROJECT_ARCHIVED = "project.archived";
    public static final String ORGANIZATION_DELETED = "organization.deleted";
    public static final String REVIEW_DECIDED = "document.review.decided";
    public static final String DOCUMENT_VERSION_CREATED = "document.version.created";

    // Routing keys pour les événements tâche / échéance
    public static final String TASK_DEADLINE_NEAR = "task.deadline.near";
    public static final String TASK_OVERDUE = "task.overdue";

    // Queues par microservice
    public static final String COLLABORATION_PROJECT_CREATED_QUEUE = "collaboration.project.created.queue";
    public static final String NOTIFICATION_TASK_DEADLINE_QUEUE = "notification.task.deadline.queue";
    public static final String NOTIFICATION_PROJECT_CLOSED_QUEUE = "notification.project.closed.queue";
    public static final String TASK_REVIEW_DECIDED_QUEUE = "task.document.review.decided.queue";
    public static final String PROJECT_REVIEW_DECIDED_QUEUE = "project.document.review.decided.queue";
    public static final String COLLABORATION_REVIEW_DECIDED_QUEUE = "collaboration.document.review.decided.queue";
    public static final String COLLABORATION_DOCUMENT_VERSION_CREATED_QUEUE =
            "collaboration.document.version.created.queue";

    // Empêche l'instanciation de cette classe
    private RabbitMQConstants() {
    }
}