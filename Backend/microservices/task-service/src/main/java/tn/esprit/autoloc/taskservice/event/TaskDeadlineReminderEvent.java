package tn.esprit.autoloc.taskservice.event;

import java.time.LocalDate;

public record TaskDeadlineReminderEvent(
        Long taskId,
        Long projectId,
        String userId,
        String taskTitle,
        LocalDate dueDate
) {
}