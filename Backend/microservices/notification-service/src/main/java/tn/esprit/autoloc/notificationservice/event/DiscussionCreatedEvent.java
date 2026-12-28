package tn.esprit.autoloc.notificationservice.event;

public record DiscussionCreatedEvent(String discussionId, String projectId, String createdBy) {
}