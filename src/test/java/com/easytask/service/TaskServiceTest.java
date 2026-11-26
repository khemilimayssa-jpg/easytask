package com.easytask.service;

import com.easytask.dto.TaskRequest;
import com.easytask.dto.TaskStatistics;
import com.easytask.entity.Task;
import com.easytask.entity.TaskStatus;
import com.easytask.exception.TaskNotFoundException;
import com.easytask.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private TaskService service;

    private Task sampleTask() {
        Task t = new Task();
        t.setId(1L);
        t.setTitle("Préparer le rapport");
        t.setDueDate(LocalDate.now().plusDays(3));
        t.setStatus(TaskStatus.EN_ATTENTE);
        return t;
    }

    @Test
    void createTask_shouldUseDefaultStatusEnAttente() {
        when(repository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        TaskRequest request = new TaskRequest("Nouvelle tâche", "desc", LocalDate.now().plusDays(1), null);

        Task result = service.createTask(request);

        assertEquals("Nouvelle tâche", result.getTitle());
        assertEquals(TaskStatus.EN_ATTENTE, result.getStatus());
        verify(repository).save(any(Task.class));
    }

    @Test
    void getAllTasks_shouldReturnList() {
        when(repository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(sampleTask(), sampleTask()));
        assertEquals(2, service.getAllTasks().size());
    }

    @Test
    void getTaskById_shouldThrowWhenNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(TaskNotFoundException.class, () -> service.getTaskById(99L));
    }

    @Test
    void updateTask_shouldModifyFields() {
        when(repository.findById(1L)).thenReturn(Optional.of(sampleTask()));
        when(repository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        TaskRequest request = new TaskRequest("Titre modifié", "nouvelle desc", LocalDate.now().plusDays(5), TaskStatus.EN_COURS);

        Task result = service.updateTask(1L, request);

        assertEquals("Titre modifié", result.getTitle());
        assertEquals(TaskStatus.EN_COURS, result.getStatus());
    }

    @Test
    void deleteTask_shouldCallRepositoryDelete() {
        Task task = sampleTask();
        when(repository.findById(1L)).thenReturn(Optional.of(task));
        service.deleteTask(1L);
        verify(repository).delete(task);
    }

    @Test
    void deleteTask_shouldThrowWhenNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertThrows(TaskNotFoundException.class, () -> service.deleteTask(5L));
        verify(repository, never()).delete(any());
    }

    @Test
    void getStatistics_shouldComputeAllCounters() {
        when(repository.count()).thenReturn(10L);
        when(repository.countByStatus(TaskStatus.TERMINEE)).thenReturn(4L);
        when(repository.countByStatus(TaskStatus.EN_COURS)).thenReturn(3L);
        when(repository.countByDueDateBeforeAndStatusNot(any(LocalDate.class), eq(TaskStatus.TERMINEE))).thenReturn(2L);

        TaskStatistics stats = service.getStatistics();

        assertEquals(10, stats.total());
        assertEquals(4, stats.terminees());
        assertEquals(3, stats.enCours());
        assertEquals(2, stats.enRetard());
    }
}
