package com.kafkaautoscaler.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.health.Liveness;
import org.eclipse.microprofile.health.Readiness;

public class HealthResource {
    
    @Liveness
    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public Response liveness() {
        return Response.ok().entity("UP").build();
    }
    
    @Readiness
    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public Response readiness() {
        // Add readiness checks here (e.g., Kafka connectivity, K8s API connectivity)
        return Response.ok().entity("UP").build();
    }
    
    @GET
    @Path("/health")
    @Produces(MediaType.TEXT_PLAIN)
    public Response health() {
        return Response.ok().entity("UP").build();
    }
}

