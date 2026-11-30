package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.catalog.BookFilter;
import bg.tuvarna.library.domain.catalog.Book;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Порт за съхранение на заглавия. */
public interface BookRepository {

    Book save(Book book);

    Optional<Book> findById(Long id);

    List<Book> search(BookFilter filter);

    List<Book> findAllById(Collection<Long> ids);

    List<Book> findAll();

    long count();
}
