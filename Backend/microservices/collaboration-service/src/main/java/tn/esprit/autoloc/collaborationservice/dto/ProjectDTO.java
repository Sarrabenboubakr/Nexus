package tn.esprit.autoloc.collaborationservice.dto;

import lombok.Data;

@Data
public class ProjectDTO {
    private Long id;
    private String name;
    private String status; // ex: ACTIVE, CLOSED
}