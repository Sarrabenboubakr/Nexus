package tn.esprit.autoloc.taskservice.event;

import java.time.LocalDate;
import java.util.UUID;

public record TaskDeadlineReminderEvent(
        UUID taskId,
        UUID projectId,
        String userId,
        String taskTitle,
        LocalDate dueDate
) {
}