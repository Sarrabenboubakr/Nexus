package tn.esprit.autoloc.taskservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.taskservice.entity.Task;
import tn.esprit.autoloc.taskservice.repository.TaskRepository;
import tn.esprit.autoloc.taskservice.repository.TaskReviewHistoryRepository;
import tn.esprit.autoloc.taskservice.service.TaskService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskWorkflowServiceTests {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskReviewHistoryRepository historyRepository;

    @InjectMocks
    private TaskService taskService;

    @Test
    void allowsTaskToEnterReviewAndRejectsInvalidTransition() {
        Task task = new Task();
        task.setStatus(Task.TaskStatus.IN_PROGRESS);
        Task invalidTransitionTask = new Task();
        invalidTransitionTask.setStatus(Task.TaskStatus.TODO);
        when(taskRepository.findById(1L)).thenReturn(Optional.of(task), Optional.of(invalidTransitionTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Task updated = taskService.updateWorkflowStatus(1L, Task.TaskStatus.IN_REVIEW);

        assertEquals(Task.TaskStatus.IN_REVIEW, updated.getStatus());
        verify(taskRepository).save(task);
        assertThrows(ResponseStatusException.class,
                () -> taskService.updateWorkflowStatus(1L, Task.TaskStatus.DONE));
    }
}