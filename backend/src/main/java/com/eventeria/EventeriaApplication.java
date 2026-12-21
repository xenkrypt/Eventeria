package com.eventeria;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EventeriaApplication {

    static {
        // pgjdbc sends the JVM zone to PostgreSQL, which rejects legacy ids such as Asia/Calcutta
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    public static void main(String[] args) {
        SpringApplication.run(EventeriaApplication.class, args);
    }
}
