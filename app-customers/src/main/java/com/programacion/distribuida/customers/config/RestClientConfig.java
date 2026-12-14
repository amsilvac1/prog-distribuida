package com.programacion.distribuida.customers.config;

import com.programacion.distribuida.customers.clients.BookRestClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.RestClientBuilder;

import java.net.URI;

@ApplicationScoped
public class RestClientConfig {

    @Inject
    @ConfigProperty(name = "app.books.url", defaultValue = "stork://books-api")
    String booksBaseUrl;

    @Produces
    @ApplicationScoped
    public BookRestClient bookRestClient() {
        return RestClientBuilder.newBuilder()
                .baseUri(URI.create(booksBaseUrl))
                .build(BookRestClient.class);
    }
}
