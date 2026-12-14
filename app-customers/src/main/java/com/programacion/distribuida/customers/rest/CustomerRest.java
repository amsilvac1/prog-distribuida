package com.programacion.distribuida.customers.rest;

import com.programacion.distribuida.customers.db.Customer;
import com.programacion.distribuida.customers.dtos.CustomerDto;
import com.programacion.distribuida.customers.dtos.PurchaseOrderDto;
import com.programacion.distribuida.customers.services.interfaces.CustomerService;
import com.programacion.distribuida.customers.services.interfaces.PurchaseOrderService;
import io.smallrye.stork.Stork;
import io.smallrye.stork.api.Service;
import io.smallrye.stork.api.ServiceInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;
import java.util.Map;

@Path("/customers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CustomerRest {

    final CustomerService customerService;
    final PurchaseOrderService purchaseOrderService;

    @ConfigProperty(name = "quarkus.http.port", defaultValue = "8090")
    Integer servicePort;

    @Inject
    public CustomerRest(CustomerService customerService, PurchaseOrderService purchaseOrderService) {
        this.customerService = customerService;
        this.purchaseOrderService = purchaseOrderService;
    }

    @GET
    public List<CustomerDto> findAll() {
        return customerService.findAll();
    }

    @GET
    @Path("/{id}")
    public Response getById(@PathParam("id") Long id) {
        return customerService.findByIdOptional(id)
                .map(Response::ok)
                .orElse(Response.status(Response.Status.NOT_FOUND))
                .build();
    }

    @GET
    @Path("/{id}/orders")
    public List<PurchaseOrderDto> getOrdersByCustomer(@PathParam("id") Long id) {
        return purchaseOrderService.findByCustomer(id);
    }

    @POST
    public Response create(Customer customer) {
        Customer created = customerService.create(customer);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @GET
    @Path("/test")
    @Produces(MediaType.TEXT_PLAIN)
    public String testStork() {
        Stork stork = Stork.getInstance();
        Map<String, Service> services = stork.getServices();
        services.forEach((serviceName, service) -> {
            System.out.println("-----------------------");
            System.out.println("Service Name: " + serviceName);

            service.getInstances()
                    .subscribe()
                    .with(list -> {
                        for (var it : list) {
                            System.out.println("Instance: " + it.getHost() + ":" + it.getPort());
                        }
                    });
        });

        Service booksService = stork.getService("books-api");
        List<ServiceInstance> instances = booksService.getInstances()
                .await()
                .indefinitely();

        ServiceInstance selected = booksService.getLoadBalancer()
                .selectServiceInstance(instances);

        var msg = "Customer service (%d) -> Selected books-api instance: %s:%d"
                .formatted(servicePort, selected.getHost(), selected.getPort());
        System.out.println(msg);

        return msg;
    }
}
