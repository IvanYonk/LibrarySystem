package bg.tuvarna.library.api.web;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.catalog.AddCopyRequest;
import bg.tuvarna.library.application.dto.catalog.BookDto;
import bg.tuvarna.library.application.dto.catalog.BookFilter;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.catalog.CopyDto;
import bg.tuvarna.library.application.dto.catalog.CreateBookRequest;
import bg.tuvarna.library.application.service.CatalogService;
import bg.tuvarna.library.domain.catalog.CopyState;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Каталог: книги и екземпляри. */
@RestController
@Tag(name = "Каталог", description = "Книги, екземпляри, архивиране, бракуване")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/api/books")
    @Operation(summary = "Справка за книги (търсене, жанр, състояние на екземпляр)")
    public List<BookDto> search(@RequestParam(required = false) String query,
                                @RequestParam(required = false) String genre,
                                @RequestParam(required = false) CopyState state) {
        return catalog.search(new BookFilter(query, genre, state));
    }

    @GetMapping("/api/books/genres")
    @Operation(summary = "Списък с жанровете в каталога")
    public List<String> genres() {
        return catalog.genres();
    }

    @GetMapping("/api/books/{id}")
    public BookDto get(@PathVariable Long id) {
        return catalog.get(id);
    }

    @PostMapping("/api/books")
    @PreAuthorize(Roles.STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавяне на нова книга с първия ѝ екземпляр")
    public BookDto addBook(Actor actor, @Valid @RequestBody CreateBookRequest request) {
        return catalog.addBook(actor, request);
    }

    @PostMapping("/api/books/{id}/copies")
    @PreAuthorize(Roles.STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавяне на екземпляр към съществуваща книга")
    public CopyDto addCopy(Actor actor, @PathVariable Long id, @Valid @RequestBody AddCopyRequest request) {
        return catalog.addCopy(actor, id, request);
    }

    @PostMapping("/api/copies/{id}/archive")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Архивиране на старо издание (след това – само читалня)")
    public CopyDto archive(Actor actor, @PathVariable Long id) {
        return catalog.archiveCopy(actor, id);
    }

    @PostMapping("/api/copies/{id}/discard")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Бракуване на повреден екземпляр")
    public CopyDto discard(Actor actor, @PathVariable Long id) {
        return catalog.discardCopy(actor, id);
    }

    @PutMapping("/api/copies/{id}/condition")
    @PreAuthorize(Roles.STAFF)
    @Operation(summary = "Отбелязване на физическото състояние на екземпляр")
    public CopyDto condition(Actor actor, @PathVariable Long id, @Valid @RequestBody ConditionRequest request) {
        return catalog.updateCondition(actor, id, request);
    }
}
