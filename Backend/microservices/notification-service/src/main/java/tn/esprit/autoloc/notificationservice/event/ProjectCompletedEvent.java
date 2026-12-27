package tn.esprit.autoloc.notificationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCompletedEvent {
    private String eventId;
    private Integer projectId;
    private String projectName;
    private UUID organizationId;
    private String previousStatus;
    private String status;
    private Integer createdBy;
    private List<String> recipientUserIds;
    private LocalDateTime completedAt;
}
