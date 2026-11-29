package com.example.bookstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class OrderLine {
    @Column(nullable = false)
    private long bookId;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private long unitPriceCents;

    protected OrderLine() {}

    public OrderLine(long bookId, int quantity, long unitPriceCents) {
        this.bookId = bookId;
        this.quantity = quantity;
        this.unitPriceCents = unitPriceCents;
    }

    public long getBookId() { return bookId; }
    public int getQuantity() { return quantity; }
    public long getUnitPriceCents() { return unitPriceCents; }
}
