package com.campus.courseqa;

import com.campus.courseqa.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Entry point of the CourseQ backend.
 *
 * <p>{@code @SpringBootApplication} enables component scanning (starting from this package),
 * auto-configuration and external configuration. Background document processing is wired in
 * {@code AsyncConfig} / {@code DocumentProcessingDispatcher}.</p>
 */
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class CourseQaApplication {

    public static void main(String[] args) {
        SpringApplication.run(CourseQaApplication.class, args);
    }
}
