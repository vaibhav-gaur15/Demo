package com.example.challenge.controller;

import com.example.challenge.model.HealthCheckResponse;
import com.example.challenge.service.HealthCheckService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthCheckController {

	private final HealthCheckService healthCheckService;

	public HealthCheckController(HealthCheckService healthCheckService) {
		this.healthCheckService = healthCheckService;
	}

	@GetMapping
	public ResponseEntity<HealthCheckResponse> health() {
		HealthCheckResponse response = healthCheckService.health();
		return ResponseEntity.ok(response);
	}
}


