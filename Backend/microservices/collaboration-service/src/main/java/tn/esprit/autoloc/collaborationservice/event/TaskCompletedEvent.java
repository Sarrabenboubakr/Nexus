package tn.esprit.autoloc.collaborationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskCompletedEvent {
    private String taskId;
    private String projectId;
    private String taskName;
    private String completedBy;
}