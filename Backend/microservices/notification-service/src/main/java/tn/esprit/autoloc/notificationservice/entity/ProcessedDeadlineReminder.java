package tn.esprit.autoloc.notificationservice.entity;

import lombok.Getter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Getter
@Document(collection = "processed_deadline_reminders")
public class ProcessedDeadlineReminder {

    @Id
    private String id;

    private Instant processedAt;

    public ProcessedDeadlineReminder() {
    }

    public ProcessedDeadlineReminder(String id, Instant processedAt) {
        this.id = id;
        this.processedAt = processedAt;
    }
}
