package com.echocache.echocache.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest (@NotBlank @Size(max=4000) String prompt){}
//holds the incoming object with the given constraints