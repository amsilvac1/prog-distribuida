package com.programacion.distribuida.customers.dtos;

import lombok.*;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineItemDto {
    private Integer idx;
    private String bookIsbn;
    private Integer quantity;
    private BookDto book;
}
