package bg.tuvarna.library.infrastructure.persistence.jpa;

import bg.tuvarna.library.domain.catalog.CopyState;
import bg.tuvarna.library.infrastructure.persistence.entity.BookEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookJpaRepository extends JpaRepository<BookEntity, Long> {

    @Query("""
        select b from BookEntity b
        where (:query is null
               or lower(b.title) like :query
               or lower(b.author) like :query
               or exists (select c.id from CopyEntity c
                          where c.bookId = b.id and lower(c.inventoryNumber) like :query))
          and (:genre is null or lower(b.genre) = :genre)
          and (:state is null
               or exists (select c2.id from CopyEntity c2 where c2.bookId = b.id and c2.state = :state))
        order by b.title
        """)
    List<BookEntity> search(@Param("query") String query, @Param("genre") String genre,
                            @Param("state") CopyState state);
}
