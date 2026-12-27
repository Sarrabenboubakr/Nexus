package tn.esprit.autoloc.projectservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCreatedEvent {
    private String eventId;
    private Integer projectId;
    private String projectName;
    private String projectDescription;
    private UUID organizationId;
    private Integer createdBy;
    private LocalDateTime createdAt;
}
