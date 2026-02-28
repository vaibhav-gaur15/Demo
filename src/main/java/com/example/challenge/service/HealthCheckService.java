package com.example.challenge.service;

import com.example.challenge.model.HealthCheckResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class HealthCheckService {

	private final String applicationName;

	public HealthCheckService(
			@Value("${spring.application.name:challenge}") String applicationName
	) {
		this.applicationName = applicationName;
	}

	public HealthCheckResponse health() {
		log.info("Performing health check for application '{}'", applicationName);

		return HealthCheckResponse.builder()
				.status("UP")
				.application(applicationName)
				.version("0.0.1-SNAPSHOT")
				.build();
	}
}


