package com.programacion.distribuida.customers.rest;

import io.vertx.core.Vertx;
import io.vertx.ext.consul.ConsulClient;
import io.vertx.ext.consul.ConsulClientOptions;
import io.vertx.ext.consul.Service;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;

@Path("/config")
@ApplicationScoped
@Produces(MediaType.TEXT_PLAIN)
public class TestConfigRest {

    @ConfigProperty(name = "quarkus.http.port", defaultValue = "8090")
    Integer port;

    @ConfigProperty(name = "app.name", defaultValue = "app-customers")
    String appName;

    @ConfigProperty(name = "consul.host", defaultValue = "127.0.0.1")
    String consulHost;

    @ConfigProperty(name = "consul.port", defaultValue = "8500")
    Integer consulPort;

    @Inject
    Vertx vertx;

    @GET
    public String testConfig() {
        Config config = ConfigProvider.getConfig();
        StringBuilder sb = new StringBuilder();

        sb.append("Config Sources:\n");
        config.getConfigSources().forEach(it -> {
            String line = "[%d] %s".formatted(it.getOrdinal(), it.getName());
            System.out.println(line);
            sb.append(line).append("\n");
        });

        String name = config.getValue("app.name", String.class);
        Optional<String> title = config.getOptionalValue("app.title", String.class);

        sb.append("---------------------------------------------\n");
        sb.append("app.name = ").append(name).append("\n");
        sb.append("app.title = ").append(title.orElse("N/A")).append("\n");
        sb.append("quarkus.http.port = ").append(port).append("\n");
        sb.append("consul = ").append(consulHost).append(":").append(consulPort).append("\n");

        return sb.toString();
    }

    @GET
    @Path("/consul")
    public String testConsulCatalog() {
        ConsulClientOptions options = new ConsulClientOptions()
                .setHost(consulHost)
                .setPort(consulPort);

        ConsulClient client = ConsulClient.create(vertx, options);
        client.catalogServiceNodes("app-books")
                .onSuccess(result -> {
                    System.out.println("Found: " + result.getList().size() + " app-books instances.");
                    for (Service service : result.getList()) {
                        System.out.println("Node: " + service.getNode());
                        System.out.println("Address: " + service.getAddress() + ":" + service.getPort());
                        System.out.println("---------------------------------------------");
                    }
                })
                .onFailure(err -> System.err.println("Failed to retrieve app-books nodes: " + err.getMessage()));

        return "Consulta enviada al catalogo de Consul para app-books (revisa la consola).";
    }
}
