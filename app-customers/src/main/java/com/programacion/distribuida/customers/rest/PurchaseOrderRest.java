package com.programacion.distribuida.customers.rest;

import com.programacion.distribuida.customers.dtos.PurchaseOrderDto;
import com.programacion.distribuida.customers.services.interfaces.PurchaseOrderService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PurchaseOrderRest {

    final PurchaseOrderService purchaseOrderService;

    @Inject
    public PurchaseOrderRest(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @GET
    public List<PurchaseOrderDto> findAll() {
        return purchaseOrderService.findAll();
    }

    @GET
    @Path("/{id}")
    public Response getById(@PathParam("id") Long id) {
        return purchaseOrderService.findByIdOptional(id)
                .map(Response::ok)
                .orElse(Response.status(Response.Status.NOT_FOUND))
                .build();
    }

    @GET
    @Path("/customer/{customerId}")
    public List<PurchaseOrderDto> findByCustomer(@PathParam("customerId") Long customerId) {
        return purchaseOrderService.findByCustomer(customerId);
    }
}
