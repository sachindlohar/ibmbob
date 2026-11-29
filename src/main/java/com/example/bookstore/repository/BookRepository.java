package com.example.bookstore.repository;

import com.example.bookstore.model.Book;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {
    Optional<Book> findByIsbn(String isbn);

    /** {@code q} must already have '!', '%' and '_' escaped with '!'. */
    @Query("""
            select b from Book b
            where lower(b.title) like lower(concat('%', :q, '%')) escape '!'
               or lower(b.author) like lower(concat('%', :q, '%')) escape '!'
            """)
    List<Book> search(@Param("q") String q, Pageable pageable);

    /** Atomic: only decrements when enough stock remains. Returns rows updated (0 or 1). */
    @Modifying(clearAutomatically = true)
    @Query("update Book b set b.stock = b.stock - :qty where b.id = :id and b.stock >= :qty")
    int decrementStock(@Param("id") Long id, @Param("qty") int qty);
}
