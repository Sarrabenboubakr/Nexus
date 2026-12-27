package tn.esprit.autoloc.organizationservice.dto;

import tn.esprit.autoloc.organizationservice.model.Member;
import java.util.UUID;

public record MemberDetails(UUID memberId, UUID userId, String jobTitle, String status,
                            boolean accountFound, String fullName, String email) {

    public static MemberDetails of(Member m, UserDto u) {
        return new MemberDetails(m.getId(), m.getUserId(), m.getJobTitle(), m.getStatus(), u != null,
                u == null ? null : u.firstName() + " " + u.lastName(),
                u == null ? null : u.email());
    }
}