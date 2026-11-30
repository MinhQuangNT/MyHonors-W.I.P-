package com.example.honorsserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HonorsServerApplication {

	// start Spring Boot so it can load the app settings and serve the API.
	public static void main(String[] args) {
		SpringApplication.run(HonorsServerApplication.class, args);
	}

}
