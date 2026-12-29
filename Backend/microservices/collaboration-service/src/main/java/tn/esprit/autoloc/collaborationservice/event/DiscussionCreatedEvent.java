package tn.esprit.autoloc.collaborationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DiscussionCreatedEvent {
    private String discussionId;
    private String projectId;
    private String createdBy;
}