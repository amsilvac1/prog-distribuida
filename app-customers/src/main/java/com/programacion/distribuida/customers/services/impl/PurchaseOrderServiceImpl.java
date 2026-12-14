package com.programacion.distribuida.customers.services.impl;

import com.programacion.distribuida.customers.clients.BookRestClient;
import com.programacion.distribuida.customers.db.LineItem;
import com.programacion.distribuida.customers.db.PurchaseOrder;
import com.programacion.distribuida.customers.dtos.BookDto;
import com.programacion.distribuida.customers.dtos.LineItemDto;
import com.programacion.distribuida.customers.dtos.PurchaseOrderDto;
import com.programacion.distribuida.customers.repo.PurchaseOrderRepository;
import com.programacion.distribuida.customers.services.interfaces.PurchaseOrderService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    final PurchaseOrderRepository purchaseOrderRepository;
    final BookRestClient bookRestClient;

    @Inject
    public PurchaseOrderServiceImpl(
            PurchaseOrderRepository purchaseOrderRepository,
            @RestClient BookRestClient bookRestClient) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.bookRestClient = bookRestClient;
    }

    private LineItemDto toLineItemDto(LineItem item) {
        BookDto book = null;
        if (item.getBookIsbn() != null) {
            try {
                book = bookRestClient.findByIsbn(item.getBookIsbn());
            } catch (WebApplicationException e) {
                if (e.getResponse() != null && e.getResponse().getStatus() == Response.Status.NOT_FOUND.getStatusCode()) {
                    book = BookDto.builder().isbn(item.getBookIsbn()).build();
                } else {
                    throw e;
                }
            }
        }

        return LineItemDto.builder()
                .idx(item.getId() != null ? item.getId().getIdx() : null)
                .bookIsbn(item.getBookIsbn())
                .quantity(item.getQuantity())
                .book(book)
                .build();
    }

    public PurchaseOrderDto toDto(PurchaseOrder order) {
        List<LineItemDto> items = order.getLineItems() == null
                ? Collections.emptyList()
                : order.getLineItems().stream()
                        .map(this::toLineItemDto)
                        .toList();

        return PurchaseOrderDto.builder()
                .id(order.getId())
                .customerId(order.getCustomer() != null ? order.getCustomer().getId() : null)
                .customerName(order.getCustomer() != null ? order.getCustomer().getName() : null)
                .customerEmail(order.getCustomer() != null ? order.getCustomer().getEmail() : null)
                .placedOn(order.getPlacedOn())
                .deliveredOn(order.getDeliveredOn())
                .status(order.getStatus())
                .total(order.getTotal())
                .lineItems(items)
                .build();
    }

    @Override
    public List<PurchaseOrderDto> findAll() {
        return purchaseOrderRepository.streamAll()
                .map(this::toDto)
                .toList();
    }

    @Override
    public Optional<PurchaseOrderDto> findByIdOptional(Long id) {
        return purchaseOrderRepository.findByIdOptional(id)
                .map(this::toDto);
    }

    @Override
    public List<PurchaseOrderDto> findByCustomer(Long customerId) {
        return purchaseOrderRepository.findByCustomer(customerId)
                .stream()
                .map(this::toDto)
                .toList();
    }
}
