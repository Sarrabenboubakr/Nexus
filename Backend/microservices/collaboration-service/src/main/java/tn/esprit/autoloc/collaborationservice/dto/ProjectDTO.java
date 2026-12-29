package tn.esprit.autoloc.collaborationservice.dto;

import lombok.Data;

@Data
public class ProjectDTO {
    private String id;
    private String name;
    private String status; // ACTIVE, CLOSED, ARCHIVED
}