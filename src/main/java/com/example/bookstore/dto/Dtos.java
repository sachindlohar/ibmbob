package com.example.bookstore.dto;

import com.example.bookstore.model.Book;
import com.example.bookstore.model.Order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 12, max = 128) String password) {}

    public record LoginRequest(
            @NotBlank @Size(max = 320) String email,
            @NotBlank @Size(max = 128) String password) {}

    public record RegisterResponse(long id, String email, String role) {}

    public record TokenResponse(String token) {}

    public record BookRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 200) String author,
            @NotBlank @Size(min = 10, max = 17) @Pattern(regexp = "^[0-9-]+X?$") String isbn,
            @NotNull @Min(0) @Max(10_000_000) Long priceCents,
            @NotNull @Min(0) @Max(1_000_000) Integer stock) {}

    public record BookResponse(long id, String title, String author, String isbn, long priceCents, int stock) {
        public static BookResponse from(Book b) {
            return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getPriceCents(), b.getStock());
        }
    }

    public record ItemRequest(
            @NotNull @Positive Long bookId,
            @NotNull @Min(1) @Max(100) Integer quantity) {}

    public record OrderRequest(@NotEmpty @Size(max = 50) List<@Valid @NotNull ItemRequest> items) {}

    public record LineResponse(long bookId, int quantity, long unitPriceCents) {}

    public record OrderResponse(long id, long totalCents, Instant createdAt, List<LineResponse> items) {
        public static OrderResponse from(Order o) {
            return new OrderResponse(
                    o.getId(),
                    o.getTotalCents(),
                    o.getCreatedAt(),
                    o.getLines().stream()
                            .map(l -> new LineResponse(l.getBookId(), l.getQuantity(), l.getUnitPriceCents()))
                            .toList());
        }
    }
}
