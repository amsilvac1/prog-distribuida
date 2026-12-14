package com.programacion.distribuida.authors.rest;

import io.vertx.core.Vertx;
import io.vertx.ext.consul.ConsulClient;
import io.vertx.ext.consul.ConsulClientOptions;
import io.vertx.ext.consul.Service;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;

@Path("/config")
@ApplicationScoped
public class TestConfigRest {

    @Inject
    @ConfigProperty(name = "quarkus.http.port", defaultValue = "8080")
    Integer port;

    // En quarkus podemos ommitir el inject
    @ConfigProperty(name = "app.name")
    String diAppName;

    @Inject
    Vertx vertx;

    @GET
    public String test() {
        // Reaizar busqueda sobre las fuentes de configuracion
        Config config = ConfigProvider.getConfig();

        // Listar las fuetnes de configuracion
        config.getConfigSources().forEach(it -> {
            System.out.printf("[%d] %s\n", it.getOrdinal(), it.getName());
        });

        // Recuparar un valor de configuracion
        String appName = config.getValue("app.name", String.class);
        Optional<String> appTitle = config.getOptionalValue("app.title", String.class);

        System.out.println("---------------------------------------------");
        System.out.println("app.name = " + appName);
        System.out.println("port = " + port);
        System.out.println("diAppName = " + diAppName);

        if (appTitle.isPresent()) {
            System.out.println("app.title = " + appTitle.get());
        } else {
            System.out.println("app.title is null");
        }

        // Sobreescribir el puerto o configuraciones -D
        // java -Dquarkus.http.port=8070 -jar build/quarkus-app/quarkus-run.jar
        return "Hello World!";
    }

    @GET
    @Path("/test2")
    public String test2() {
        ConsulClientOptions options = new ConsulClientOptions()
                .setHost("127.0.0.1")
                .setPort(8500);

        ConsulClient client = ConsulClient.create(vertx, options);
        // Realizar una llamada a la API de Consul para obtener los nodos del servicio
        var response = client.catalogServiceNodes("app-authors");

        response.onComplete(it -> {
            if (it.succeeded()) {
                System.out.println("Found: " + it.result().getList().size() + " services.");
                for (Service service : it.result().getList()) {
                    System.out.println("Service Node: " + service.getNode());
                    System.out.println("Service Address: " + service.getAddress());
                    System.out.println("Service Port: " + service.getPort());
                    System.out.println("---------------------------------------------");
                }
            } else {
                System.err.println("Failed to retrieve service nodes: " + it.cause().getMessage());
            }
        });
        return "Hello World 2!";
    }
}