package com.aspect.knowledgesharing;

import com.aspect.knowledgesharing.config.database.logger.DatabaseInfoLogger;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

import java.time.LocalDateTime;


@SpringBootApplication(scanBasePackages = {"com.aspect.knowledgesharing"})
public class KnowledgeSharingApplication {

	public static void main(String[] args) {
		SpringApplication.run(KnowledgeSharingApplication.class, args);
	}

}
