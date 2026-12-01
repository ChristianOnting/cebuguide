package com.cebuguide.backend.dto;

import jakarta.validation.constraints.Size;

public record NoteRequest(@Size(max = 200, message = "A note can have at most 200 characters.") String note) {
}
