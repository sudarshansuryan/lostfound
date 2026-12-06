package com.lostfound.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/** Form data sent by the report page (multipart/form-data). */
public record ItemForm(
        @NotNull(message = "Type (LOST/FOUND) is required") Item.Type type,
        @NotBlank(message = "Please enter the item name") @Size(max = 120) String title,
        @Size(max = 2000) String description,
        @Size(max = 50) String category,
        @Size(max = 50) String color,
        @Size(max = 200) String location,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate eventDate,
        @NotBlank(message = "Please enter your name") @Size(max = 100) String contactName,
        @NotBlank(message = "Please enter a phone number or email") @Size(max = 150) String contactInfo,
        MultipartFile image
) {
}
