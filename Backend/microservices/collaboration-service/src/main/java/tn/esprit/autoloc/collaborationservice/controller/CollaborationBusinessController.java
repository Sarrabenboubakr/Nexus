package tn.esprit.autoloc.collaborationservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.collaborationservice.business.CollaborationBusinessService;
import tn.esprit.autoloc.collaborationservice.entity.Discussion;
import tn.esprit.autoloc.collaborationservice.entity.Message;

@RestController
@RequestMapping("/api/business")
@RequiredArgsConstructor
public class CollaborationBusinessController {

    private final CollaborationBusinessService businessService;

    // Endpoint pour tester la Fonctionnalité Synchrone 1
    @PostMapping("/discussions-with-validation")
    @ResponseStatus(HttpStatus.CREATED)
    public Discussion createValidatedDiscussion(@RequestBody Discussion discussion) {
        return businessService.createDiscussionWithValidation(discussion);
    }

    // Endpoint pour tester la Fonctionnalité Synchrone 2
    @PostMapping("/discussions/{discussionId}/messages-with-validation")
    @ResponseStatus(HttpStatus.CREATED)
    public Message addValidatedMessage(
            @PathVariable String discussionId,
            @RequestBody Message message) {
        return businessService.addMessageWithSyncValidation(discussionId, message);
    }
    @GetMapping("/messages/{messageId}/author-name")
    public String getAuthorName(@PathVariable String messageId) {
        return businessService.getMessageAuthorName(messageId);
    }
    @PutMapping("/discussions/{discussionId}/close")
    public Discussion closeDiscussion(@PathVariable String discussionId, @RequestParam String userId) {
        return businessService.closeDiscussionWithSyncValidation(discussionId, userId);
    }
}