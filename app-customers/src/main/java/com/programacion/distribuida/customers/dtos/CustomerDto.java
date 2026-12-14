package com.programacion.distribuida.customers.dtos;

import lombok.*;

import java.util.List;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDto {
    private Long id;
    private String name;
    private String email;
    private Integer version;
    private List<PurchaseOrderDto> purchaseOrders;
}
