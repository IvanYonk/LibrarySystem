package bg.tuvarna.library.infrastructure.persistence.adapter;

import bg.tuvarna.library.application.dto.catalog.BookFilter;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.infrastructure.persistence.entity.BookEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.CopyEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.BookJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.jpa.CopyJpaRepository;
import bg.tuvarna.library.infrastructure.persistence.mapper.EntityMapper;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Адаптери за каталога: книги и екземпляри. */
public final class JpaCatalogRepositories {

    private JpaCatalogRepositories() {
    }

    @Repository
    public static class Books implements BookRepository {

        private final BookJpaRepository jpa;

        public Books(BookJpaRepository jpa) {
            this.jpa = jpa;
        }

        @Override
        public Book save(Book book) {
            BookEntity entity = book.getId() == null
                ? new BookEntity()
                : jpa.findById(book.getId()).orElseGet(BookEntity::new);
            BookEntity saved = jpa.save(EntityMapper.copyInto(book, entity));
            book.assignId(saved.getId());
            return book;
        }

        @Override
        public Optional<Book> findById(Long id) {
            return jpa.findById(id).map(EntityMapper::toDomain);
        }

        @Override
        public List<Book> search(BookFilter filter) {
            return jpa.search(Like.pattern(filter.query()), Like.exact(filter.genre()), filter.copyState()).stream()
                .map(EntityMapper::toDomain)
                .toList();
        }

        @Override
        public List<Book> findAllById(Collection<Long> ids) {
            return ids.isEmpty() ? List.of() : jpa.findAllById(ids).stream().map(EntityMapper::toDomain).toList();
        }

        @Override
        public List<Book> findAll() {
            return jpa.findAll().stream().map(EntityMapper::toDomain).toList();
        }

        @Override
        public long count() {
            return jpa.count();
        }
    }

    @Repository
    public static class Copies implements CopyRepository {

        private final CopyJpaRepository jpa;

        public Copies(CopyJpaRepository jpa) {
            this.jpa = jpa;
        }

        @Override
        public Copy save(Copy copy) {
            CopyEntity entity = copy.getId() == null
                ? new CopyEntity()
                : jpa.findById(copy.getId()).orElseGet(CopyEntity::new);
            CopyEntity saved = jpa.save(EntityMapper.copyInto(copy, entity));
            copy.assignId(saved.getId());
            return copy;
        }

        @Override
        public Optional<Copy> findById(Long id) {
            return jpa.findById(id).map(EntityMapper::toDomain);
        }

        @Override
        public Optional<Copy> findByIdForUpdate(Long id) {
            return jpa.lockById(id).map(EntityMapper::toDomain);
        }

        @Override
        public Optional<Copy> findByInventoryNumberForUpdate(String inventoryNumber) {
            return jpa.lockByInventoryNumber(inventoryNumber).map(EntityMapper::toDomain);
        }

        @Override
        public boolean existsByInventoryNumber(String inventoryNumber) {
            return jpa.existsByInventoryNumberIgnoreCase(inventoryNumber);
        }

        @Override
        public List<Copy> findByBookIds(Collection<Long> bookIds) {
            return bookIds.isEmpty() ? List.of()
                : jpa.findByBookIdIn(bookIds).stream().map(EntityMapper::toDomain).toList();
        }

        @Override
        public List<Copy> findAllById(Collection<Long> ids) {
            return ids.isEmpty() ? List.of() : jpa.findAllById(ids).stream().map(EntityMapper::toDomain).toList();
        }
    }
}
