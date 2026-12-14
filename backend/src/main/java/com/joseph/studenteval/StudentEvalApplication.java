package com.joseph.studenteval;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@SpringBootApplication
@RestController
public class StudentEvalApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentEvalApplication.class, args);
    }

    /**
     * Simple liveness probe so the running backend can be verified
     * from a browser or curl without touching the database.
     */
    @GetMapping("/api/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "app", "student-eval"
        );
    }
}
