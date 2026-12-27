package tn.esprit.autoloc.taskservice.repository;

import tn.esprit.autoloc.taskservice.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByDueDateAndStatusNot(LocalDate dueDate, Task.TaskStatus excludedStatus);
}