package tn.esprit.autoloc.projectservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.autoloc.projectservice.client.OrganizationClient;
import tn.esprit.autoloc.projectservice.entity.Project;
import tn.esprit.autoloc.projectservice.entity.ProjectMember;
import tn.esprit.autoloc.projectservice.event.ProjectCompletedEvent;
import tn.esprit.autoloc.projectservice.event.ProjectCreatedEvent;
import tn.esprit.autoloc.projectservice.event.ProjectEventPublisher;
import tn.esprit.autoloc.projectservice.repository.MilestoneRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectMemberRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectParticipantRepository;
import tn.esprit.autoloc.projectservice.repository.ProjectRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectEventMessagingTest {

    @Mock
    private ProjectRepository repo;
    @Mock
    private MilestoneRepository milestoneRepo;
    @Mock
    private ProjectMemberRepository memberRepo;
    @Mock
    private ProjectParticipantRepository participantRepo;
    @Mock
    private OrganizationClient organizationClient;
    @Mock
    private ProjectEventPublisher projectEventPublisher;

    @InjectMocks
    private ProjectService projectService;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void createProject_publishesProjectCreatedEvent() {
        UUID orgId = UUID.randomUUID();
        Project input = new Project();
        input.setOrganizationId(orgId);
        input.setName("Nexus Portal");
        input.setDescription("Plateforme collaborative");
        input.setCreatedBy(7);

        Project saved = new Project();
        saved.setId(42);
        saved.setOrganizationId(orgId);
        saved.setName("Nexus Portal");
        saved.setDescription("Plateforme collaborative");
        saved.setCreatedBy(7);
        saved.setCreatedAt(LocalDateTime.now());

        when(organizationClient.getOrganizationById(orgId)).thenReturn(Map.of("status", "ACTIVE"));
        when(repo.save(any(Project.class))).thenReturn(saved);

        Project result = projectService.create(input);

        assertThat(result.getId()).isEqualTo(42);
        verify(projectEventPublisher).publishProjectCreated(saved);
    }

    @Test
    void publishProjectCreated_sendsExpectedPayloadToRabbitMQ() {
        ProjectEventPublisher publisher = new ProjectEventPublisher(rabbitTemplate);

        UUID orgId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        Project project = new Project();
        project.setId(15);
        project.setName("Projet Alpha");
        project.setDescription("Description Alpha");
        project.setOrganizationId(orgId);
        project.setCreatedBy(3);
        project.setCreatedAt(now);

        publisher.publishProjectCreated(project);

        ArgumentCaptor<ProjectCreatedEvent> captor = ArgumentCaptor.forClass(ProjectCreatedEvent.class);
        ArgumentCaptor<MessagePostProcessor> processorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(eq("project.exchange"), eq("project.created"), captor.capture(), processorCaptor.capture());

        ProjectCreatedEvent sent = captor.getValue();
        assertThat(sent.getEventId()).isNotBlank();
        assertThat(sent.getProjectId()).isEqualTo(15);
        assertThat(sent.getProjectName()).isEqualTo("Projet Alpha");
        assertThat(sent.getProjectDescription()).isEqualTo("Description Alpha");
        assertThat(sent.getOrganizationId()).isEqualTo(orgId);
        assertThat(sent.getCreatedBy()).isEqualTo(3);
        assertThat(sent.getCreatedAt()).isEqualTo(now);

        Message processed = processorCaptor.getValue().postProcessMessage(new Message(new byte[0], new MessageProperties()));
        assertThat(processed.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }

    @Test
    void updateProject_toFinishedStatus_publishesProjectCompletedEvent() {
        UUID orgId = UUID.randomUUID();
        Project existing = new Project();
        existing.setId(10);
        existing.setOrganizationId(orgId);
        existing.setName("Nexus Core");
        existing.setStatus("IN_PROGRESS");
        existing.setCreatedBy(5);

        Project updateInput = new Project();
        updateInput.setOrganizationId(orgId);
        updateInput.setName("Nexus Core");
        updateInput.setStatus("COMPLETED");

        ProjectMember member = new ProjectMember();
        member.setUserId(12);

        when(repo.findById(10)).thenReturn(Optional.of(existing));
        when(repo.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepo.findByProjectId(10)).thenReturn(List.of(member));

        projectService.update(10, updateInput);

        verify(projectEventPublisher).publishProjectCompleted(
                eq(existing),
                eq("IN_PROGRESS"),
                eq(List.of("5", "12"))
        );
    }

    @Test
    void updateProject_alreadyFinished_doesNotRepublish() {
        Project existing = new Project();
        existing.setId(11);
        existing.setName("Nexus Done");
        existing.setStatus("COMPLETED");

        Project updateInput = new Project();
        updateInput.setName("Nexus Done");
        updateInput.setStatus("COMPLETED");

        when(repo.findById(11)).thenReturn(Optional.of(existing));
        when(repo.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        projectService.update(11, updateInput);

        verify(projectEventPublisher, never()).publishProjectCompleted(any(), any(), any());
    }

    @Test
    void publishProjectCompleted_sendsExpectedPayloadToRabbitMQ() {
        ProjectEventPublisher publisher = new ProjectEventPublisher(rabbitTemplate);

        UUID orgId = UUID.randomUUID();
        Project project = new Project();
        project.setId(22);
        project.setName("Projet Beta");
        project.setOrganizationId(orgId);
        project.setStatus("FINISHED");
        project.setCreatedBy(8);

        publisher.publishProjectCompleted(project, "IN_PROGRESS", List.of("8", "9"));

        ArgumentCaptor<ProjectCompletedEvent> captor = ArgumentCaptor.forClass(ProjectCompletedEvent.class);
        ArgumentCaptor<MessagePostProcessor> processorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(eq("project.exchange"), eq("project.completed"), captor.capture(), processorCaptor.capture());

        ProjectCompletedEvent sent = captor.getValue();
        assertThat(sent.getEventId()).isNotBlank();
        assertThat(sent.getProjectId()).isEqualTo(22);
        assertThat(sent.getProjectName()).isEqualTo("Projet Beta");
        assertThat(sent.getPreviousStatus()).isEqualTo("IN_PROGRESS");
        assertThat(sent.getStatus()).isEqualTo("FINISHED");
        assertThat(sent.getRecipientUserIds()).containsExactly("8", "9");

        Message processed = processorCaptor.getValue().postProcessMessage(new Message(new byte[0], new MessageProperties()));
        assertThat(processed.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }
}
