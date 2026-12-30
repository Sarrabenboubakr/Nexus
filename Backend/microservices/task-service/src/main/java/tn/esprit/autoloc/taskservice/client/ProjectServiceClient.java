package tn.esprit.autoloc.taskservice.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.taskservice.dto.MilestoneSummaryDto;
import tn.esprit.autoloc.taskservice.dto.ProjectMemberDto;
import tn.esprit.autoloc.taskservice.dto.ProjectSummaryDto;

import java.util.List;
import java.util.UUID;

@Component
public class ProjectServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ProjectServiceClient.class);

    private final RestClient restClient;

    public ProjectServiceClient(
            @Value("${project-service.base-url:http://localhost:8084}") String projectServiceBaseUrl
    ) {
        this.restClient = RestClient.builder()
                .baseUrl(projectServiceBaseUrl)
                .requestInterceptor((request, body, execution) -> {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth instanceof JwtAuthenticationToken jwtAuth) {
                        request.getHeaders().set(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + jwtAuth.getToken().getTokenValue()
                        );
                    }
                    return execution.execute(request, body);
                })
                .build();
    }

    public ProjectSummaryDto getProjectById(UUID projectId) {
        try {
            ProjectSummaryDto project = restClient.get()
                    .uri("/api/projects/{id}", projectId)
                    .retrieve()
                    .body(ProjectSummaryDto.class);
            if (project == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + projectId + " not found");
            }
            log.info("Projet récupéré depuis project-service : id={}, status={}", project.id(), project.status());
            return project;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Project " + projectId + " not found in project-service", ex);
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "project-service is unreachable", ex);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to retrieve project " + projectId + " from project-service", ex);
        }
    }

    public List<MilestoneSummaryDto> getMilestonesByProject(UUID projectId) {
        try {
            List<MilestoneSummaryDto> milestones = restClient.get()
                    .uri("/api/projects/{id}/milestones", projectId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<MilestoneSummaryDto>>() {});
            return milestones != null ? milestones : List.of();
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "project-service is unreachable", ex);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to retrieve milestones of project " + projectId, ex);
        }
    }

    public List<ProjectMemberDto> getMembersByProject(UUID projectId) {
        try {
            List<ProjectMemberDto> members = restClient.get()
                    .uri("/api/projects/{id}/members", projectId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<ProjectMemberDto>>() {});
            return members != null ? members : List.of();
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "project-service is unreachable", ex);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Failed to retrieve members of project " + projectId, ex);
        }
    }
}