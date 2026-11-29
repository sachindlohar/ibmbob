package com.example.bookstore.controller;

import com.example.bookstore.dto.Dtos.BookRequest;
import com.example.bookstore.dto.Dtos.BookResponse;
import com.example.bookstore.exception.ApiException;
import com.example.bookstore.model.Book;
import com.example.bookstore.repository.BookRepository;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
public class BookController {
    private final BookRepository books;

    public BookController(BookRepository books) {
        this.books = books;
    }

    @GetMapping
    public List<BookResponse> search(@RequestParam(defaultValue = "") String q) {
        String bounded = q.length() > 100 ? q.substring(0, 100) : q;
        String escaped = bounded.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return books.search(escaped, PageRequest.of(0, 100, Sort.by("title"))).stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public BookResponse get(@PathVariable long id) {
        return BookResponse.from(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse create(@Valid @RequestBody BookRequest req) {
        if (books.findByIsbn(req.isbn()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "ISBN already exists");
        }
        Book saved = books.save(new Book(req.title(), req.author(), req.isbn(), req.priceCents(), req.stock()));
        return BookResponse.from(saved);
    }

    @PutMapping("/{id}")
    public BookResponse update(@PathVariable long id, @Valid @RequestBody BookRequest req) {
        Book book = find(id);
        books.findByIsbn(req.isbn()).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new ApiException(HttpStatus.CONFLICT, "ISBN already exists");
        });
        book.update(req.title(), req.author(), req.isbn(), req.priceCents(), req.stock());
        return BookResponse.from(books.save(book));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        books.delete(find(id));
    }

    private Book find(long id) {
        return books.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not found"));
    }
}
