package com.smartcampus.resource;

// ===== PART 1, TASK 1.2: The "Discovery" Endpoint =====

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

@Path("/")
public class DiscoveryResource {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response discover() {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("name", "Smart Campus Sensor & Room Management API");
        metadata.put("version", "1.0");
        metadata.put("description", "RESTful API for managing campus rooms, sensors, and sensor readings.");
        metadata.put("admin_contact", "admin@smartcampus.westminster.ac.uk");

        Map<String, String> resources = new LinkedHashMap<>();
        resources.put("rooms", "/api/v1/rooms");
        resources.put("sensors", "/api/v1/sensors");
        metadata.put("resources", resources);

        Map<String, String> documentation = new LinkedHashMap<>();
        documentation.put("rooms_collection", "/api/v1/rooms");
        documentation.put("room_detail", "/api/v1/rooms/{roomId}");
        documentation.put("sensors_collection", "/api/v1/sensors");
        documentation.put("sensor_readings", "/api/v1/sensors/{sensorId}/readings");
        metadata.put("links", documentation);

        return Response.ok(metadata).build();
    }
}
