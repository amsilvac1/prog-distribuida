package com.programacion.distribuida.books.rest;

import com.programacion.distribuida.books.dtos.BookDto;
import com.programacion.distribuida.books.services.interfaces.BookService;
import io.smallrye.stork.Stork;
import io.smallrye.stork.api.Service;
import io.smallrye.stork.api.ServiceInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;

@Path("/books")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BookRest {

    final BookService bookService;

    @Inject
    public BookRest(BookService bookService) {
        this.bookService = bookService;
    }

    @GET
    public List<BookDto> findAll() {
        return bookService.findAll();
    }

    @GET
    @Path("/{isbn}")
    public Response getById(@PathParam("isbn") String isbn) {
        return  bookService.findByIdOptional(isbn)
                .map(Response::ok)
                .orElse(Response.status(Response.Status.NOT_FOUND))
                .build();
    }

    @GET
    @Path("test")
    public String test() {
        Stork stork = Stork.getInstance();
        // Imprimir el contenido del registro de servicios
        Map<String, Service> services = stork.getServices();
        services.forEach((serviceName, service) -> {
            System.out.println("-----------------------");
            System.out.println("Service Name: " + serviceName);

            service.getInstances()
                    .subscribe()
                    .with(list -> {
                        for (var it: list) {
                            System.out.println("Instance: " + it.getHost() + ":" + it.getPort());
                        }
                    });
        });

        // Buscar el servicio "authors-api" y obtener sus instancias
        Service authorsService = stork.getService("authors-api");
        List<ServiceInstance> instances = authorsService.getInstances()
                .await()
                .indefinitely();

        ServiceInstance serviceInstance = authorsService.getLoadBalancer()
                .selectServiceInstance(instances);

        var ser = "Selected Service Instance: %s:%d".formatted(serviceInstance.getHost(), serviceInstance.getPort());
        System.out.println(ser);

        return "Test";
    }
}