package tn.esprit.autoloc.taskservice.messaging;

import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tn.esprit.autoloc.rabbitmq.constants.RabbitMQConstants;
import tn.esprit.autoloc.rabbitmq.event.DocumentWorkflowEvent;
import tn.esprit.autoloc.taskservice.service.TaskService;

@Component
public class TaskReviewDecidedListener {

    private static final Logger log = LoggerFactory.getLogger(TaskReviewDecidedListener.class);

    private final TaskService taskService;

    public TaskReviewDecidedListener(TaskService taskService) {
        this.taskService = taskService;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = RabbitMQConstants.TASK_REVIEW_DECIDED_QUEUE, durable = "true"),
            exchange = @Exchange(value = RabbitMQConstants.EXCHANGE_NAME, type = "topic"),
            key = RabbitMQConstants.REVIEW_DECIDED))
    public void onReviewDecided(DocumentWorkflowEvent event) {
        taskService.recordReviewDecision(event);
        log.info("Décision de review traitée [eventId={}, reviewId={}, taskId={}]",
                event.eventId(), event.reviewId(), event.taskId());
    }
}