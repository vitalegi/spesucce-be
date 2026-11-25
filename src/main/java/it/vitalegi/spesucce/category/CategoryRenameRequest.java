package it.vitalegi.spesucce.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Il tipo di una categoria non si modifica: cambierebbe il significato delle entry esistenti. */
public record CategoryRenameRequest(@NotBlank @Size(max = 100) String name) {
}
