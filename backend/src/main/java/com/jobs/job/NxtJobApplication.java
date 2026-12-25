package com.jobs.job;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class NxtJobApplication {
	public static void main(String[] args) {


		SpringApplication.run(NxtJobApplication.class, args);
	}

}
