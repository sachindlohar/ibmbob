package com.example.bookstore.service;

import com.example.bookstore.dto.Dtos.ItemRequest;
import com.example.bookstore.dto.Dtos.OrderResponse;
import com.example.bookstore.exception.ApiException;
import com.example.bookstore.model.Book;
import com.example.bookstore.model.Order;
import com.example.bookstore.model.OrderLine;
import com.example.bookstore.repository.BookRepository;
import com.example.bookstore.repository.OrderRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final BookRepository books;
    private final OrderRepository orders;

    public OrderService(BookRepository books, OrderRepository orders) {
        this.books = books;
        this.orders = orders;
    }

    /** All-or-nothing: any ApiException rolls back stock decrements made earlier in the loop. */
    @Transactional
    public OrderResponse place(long userId, List<ItemRequest> items) {
        if (items.stream().map(ItemRequest::bookId).distinct().count() != items.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid request");
        }
        long total = 0;
        List<OrderLine> lines = new ArrayList<>();
        for (ItemRequest item : items) {
            Book book = books.findById(item.bookId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Book not found"));
            if (books.decrementStock(book.getId(), item.quantity()) == 0) {
                throw new ApiException(HttpStatus.CONFLICT, "Insufficient stock");
            }
            total += book.getPriceCents() * item.quantity();
            lines.add(new OrderLine(book.getId(), item.quantity(), book.getPriceCents()));
        }
        return OrderResponse.from(orders.save(new Order(userId, total, lines)));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listForUser(long userId) {
        return orders.findByUserIdOrderByIdDesc(userId).stream().map(OrderResponse::from).toList();
    }
}
