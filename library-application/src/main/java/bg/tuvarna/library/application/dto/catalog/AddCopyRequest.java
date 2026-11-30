package bg.tuvarna.library.application.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddCopyRequest(@NotBlank @Size(max = 30) String inventoryNumber) {
}
