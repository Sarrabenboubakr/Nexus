package tn.esprit.autoloc.notificationservice.dto;

import java.time.LocalDate;

public record TaskDeadlineReminderEvent(
        Long taskId,
        Long projectId,
        Long userId,
        String taskTitle,
        LocalDate dueDate
) {
}
