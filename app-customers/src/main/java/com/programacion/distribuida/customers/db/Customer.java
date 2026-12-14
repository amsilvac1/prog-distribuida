package com.programacion.distribuida.customers.db;

import jakarta.json.bind.annotation.JsonbTransient;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Entity
@Table(name = "customer")
@Getter
@Setter
@ToString
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String email;

    @Version
    private Integer version;

    @OneToMany(mappedBy = "customer")
    @JsonbTransient
    @ToString.Exclude
    private List<PurchaseOrder> purchaseOrders;
}
