package bg.tuvarna.library.application.dto.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Нова книга заедно с първия ѝ екземпляр. */
public record CreateBookRequest(
    @NotBlank @Size(max = 30) String inventoryNumber,
    @NotBlank @Size(max = 300) String title,
    @NotBlank @Size(max = 200) String author,
    @NotBlank @Size(max = 100) String genre,
    @NotNull @Min(1450) @Max(3000) Integer publicationYear,
    @Size(max = 4000) String description
) {
}
