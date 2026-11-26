package com.easytask.dto;

import com.easytask.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record TaskRequest(
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 150, message = "Titre trop long (150 max)") String title,
        @Size(max = 5000, message = "Description trop longue") String description,
        @NotNull(message = "La date limite est obligatoire") LocalDate dueDate,
        TaskStatus status) {
}
