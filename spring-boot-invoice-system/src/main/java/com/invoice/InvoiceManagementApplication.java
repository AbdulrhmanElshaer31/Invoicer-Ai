package com.invoice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Application Class
 * This is the entry point of the Invoice Management System.
 * Run this class to start the application.
 */
@SpringBootApplication
public class InvoiceManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(InvoiceManagementApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("Invoice Management System Started!");
        System.out.println("API: http://localhost:8080/api");
        System.out.println("H2 Console: http://localhost:8080/h2-console");
        System.out.println("========================================\n");
    }
}
