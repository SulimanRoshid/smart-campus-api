package com.smartcampus;

// ===== PART 1, TASK 1.1: Project & Application Configuration =====

import org.glassfish.jersey.server.ResourceConfig;

import javax.ws.rs.ApplicationPath;

@ApplicationPath("/api/v1")
public class SmartCampusApplication extends ResourceConfig {

    public SmartCampusApplication() {
        packages("com.smartcampus.resource",
                 "com.smartcampus.mapper",
                 "com.smartcampus.filter");
    }
}
