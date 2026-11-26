package com.easytask.service;

import com.easytask.dto.TaskRequest;
import com.easytask.dto.TaskStatistics;
import com.easytask.entity.Task;
import com.easytask.entity.TaskStatus;
import com.easytask.exception.TaskNotFoundException;
import com.easytask.repository.TaskRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public List<Task> getAllTasks() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    public Task getTaskById(Long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public Task createTask(TaskRequest request) {
        Task task = new Task();
        apply(task, request);
        return repository.save(task);
    }

    public Task updateTask(Long id, TaskRequest request) {
        Task task = getTaskById(id);
        apply(task, request);
        return repository.save(task);
    }

    public void deleteTask(Long id) {
        repository.delete(getTaskById(id));
    }

    public TaskStatistics getStatistics() {
        return new TaskStatistics(
                repository.count(),
                repository.countByStatus(TaskStatus.TERMINEE),
                repository.countByStatus(TaskStatus.EN_COURS),
                repository.countByDueDateBeforeAndStatusNot(LocalDate.now(), TaskStatus.TERMINEE));
    }

    private void apply(Task task, TaskRequest request) {
        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setStatus(request.status() != null ? request.status() : TaskStatus.EN_ATTENTE);
    }
}
