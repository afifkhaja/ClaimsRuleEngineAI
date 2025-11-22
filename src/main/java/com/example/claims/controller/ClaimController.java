package com.example.claims.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import com.example.claims.model.Claim;
import com.example.claims.service.ClaimService;

@RestController
@RequestMapping("/claims")

public class ClaimController {
	
	private final ClaimService claimService;
	
	public ClaimController(ClaimService claimService) {
		this.claimService = claimService;
	}
	
	@PostMapping(consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
	public Claim createClaim(@RequestBody String description) {
		return claimService.createAndTriageClaim(description);
	}
	
	@GetMapping("/{id}")
	public Claim getClaim(@PathVariable Long id) {
		return claimService.getClaim(id);
	}
	
	@GetMapping
	public List<Claim> listClaims(){
		return claimService.listClaims();
	}
	
}