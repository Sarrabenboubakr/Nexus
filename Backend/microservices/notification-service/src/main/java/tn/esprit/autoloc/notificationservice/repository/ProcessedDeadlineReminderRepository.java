package tn.esprit.autoloc.notificationservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.autoloc.notificationservice.entity.ProcessedDeadlineReminder;

public interface ProcessedDeadlineReminderRepository
        extends MongoRepository<ProcessedDeadlineReminder, String> {
}
