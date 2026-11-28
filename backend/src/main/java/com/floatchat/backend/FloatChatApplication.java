package com.floatchat.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * FloatChat - SIH25040
 * Entry point for the Spring Boot API Gateway.
 *
 * Responsibilities of this service (per the system architecture):
 *   React (frontend) --> Spring Boot (this service) --> PostgreSQL
 *                                                 \--> Python AI micro-service
 *
 * The Spring Boot layer owns authentication/authorization, persistence of ARGO
 * float/measurement data, dashboard aggregation, PDF report generation and
 * admin operations. It never talks to an LLM directly - all natural language
 * understanding is delegated to the Python AI service via REST, keeping this
 * layer a thin, secure, well-typed gateway.
 */
@SpringBootApplication
public class FloatChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(FloatChatApplication.class, args);
    }
}
