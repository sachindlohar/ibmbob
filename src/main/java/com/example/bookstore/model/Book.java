package com.example.bookstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 200)
    private String author;

    @Column(nullable = false, unique = true, length = 17)
    private String isbn;

    @Column(nullable = false)
    private long priceCents;

    @Column(nullable = false)
    private int stock;

    protected Book() {}

    public Book(String title, String author, String isbn, long priceCents, int stock) {
        update(title, author, isbn, priceCents, stock);
    }

    public void update(String title, String author, String isbn, long priceCents, int stock) {
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.priceCents = priceCents;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public String getIsbn() { return isbn; }
    public long getPriceCents() { return priceCents; }
    public int getStock() { return stock; }
}
