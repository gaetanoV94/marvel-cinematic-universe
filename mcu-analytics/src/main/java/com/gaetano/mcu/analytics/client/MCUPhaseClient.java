package com.gaetano.mcu.analytics.client;

import com.gaetano.mcu.analytics.dto.MCUPhaseDTO;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;

@RegisterRestClient(configKey = "mcu-api")
@Path("/api/phases")
@Produces(MediaType.APPLICATION_JSON)
public interface MCUPhaseClient {

    @GET
    List<MCUPhaseDTO> getAllPhases();
}
