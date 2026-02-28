package com.example.challenge.controller;

import com.example.challenge.model.HealthCheckResponse;
import com.example.challenge.service.HealthCheckService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class HealthCheckControllerTest {

	@Mock
	private HealthCheckService healthCheckService;

	@InjectMocks
	private HealthCheckController healthCheckController;

	@BeforeEach
	void setUp() {
		MockitoAnnotations.openMocks(this);
	}

	@Test
	void health_returnsUpStatus() {
		HealthCheckResponse expectedResponse = HealthCheckResponse.builder()
				.status("UP")
				.application("demo")
				.version("0.0.1-SNAPSHOT")
				.build();

		when(healthCheckService.health()).thenReturn(expectedResponse);

		ResponseEntity<HealthCheckResponse> responseEntity = healthCheckController.health();

		assertThat(responseEntity.getStatusCode().is2xxSuccessful()).isTrue();
		assertThat(responseEntity.getBody()).isNotNull();
		assertThat(responseEntity.getBody().getStatus()).isEqualTo("UP");
		assertThat(responseEntity.getBody().getApplication()).isEqualTo("demo");
	}
}


