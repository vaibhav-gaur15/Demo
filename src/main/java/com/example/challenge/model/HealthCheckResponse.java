package com.example.challenge.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class HealthCheckResponse {

	private String status;
	private String application;
	private String version;
}


