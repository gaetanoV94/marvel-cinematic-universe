package com.gaetano.mcu.analytics;

import com.gaetano.mcu.analytics.client.MCUPhaseClient;
import com.gaetano.mcu.analytics.dto.MCUPhaseDTO;

import org.eclipse.microprofile.rest.client.inject.RestClient;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/api/analytics")
@Produces(MediaType.APPLICATION_JSON)
public class AnalyticsResource {

    @Inject
    @RestClient
    MCUPhaseClient mcuPhaseClient;

    @GET
    @Path("/phases")
    public List<MCUPhaseDTO> getPhases() {
        return mcuPhaseClient.getAllPhases();
    }
}