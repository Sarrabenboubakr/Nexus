package tn.esprit.autoloc.notificationservice.event;

public record MentionEvent(String messageId, String discussionId, String authorId, String mentionedUserId) {
}