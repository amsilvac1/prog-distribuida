package com.programacion.distribuida.customers.db;

import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "lineitem")
@Getter
@Setter
@ToString
public class LineItem {

    @EmbeddedId
    private LineItemId id;

    @ManyToOne
    @MapsId("orderId")
    @JoinColumn(name = "order_id")
    @JsonbTransient
    @ToString.Exclude
    private PurchaseOrder purchaseOrder;

    @Column(name = "book_isbn")
    private String bookIsbn;

    private Integer quantity;
}
