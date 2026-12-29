package tn.esprit.autoloc.collaborationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MentionEvent {
    private String messageId;
    private String discussionId;
    private String authorId;
    private String mentionedUserId;
}