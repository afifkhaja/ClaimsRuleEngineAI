package com.example.claims.service;

import com.example.claims.model.Claim;
import com.example.claims.model.LlmTriageResult;
import com.example.claims.repository.ClaimRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final BedrockTriageService bedrockTriageService;

    public ClaimService(ClaimRepository claimRepository,
                        BedrockTriageService bedrockTriageService) {
        this.claimRepository = claimRepository;
        this.bedrockTriageService = bedrockTriageService;
    }

    public Claim createAndTriageClaim(String description) {
        Claim claim = new Claim();
        claim.setDescription(description);
        claim.setCreatedAt(LocalDateTime.now());

        // Save initial claim
        claim = claimRepository.save(claim);

        // Call LLM
        LlmTriageResult triage = bedrockTriageService.triage(description);

        // 👇 CRITICAL: copy all 3 values
        claim.setSeverity(triage.getSeverity());
        claim.setDecision(triage.getDecision());
        claim.setRationale(triage.getRationale());

        // Optional: debug
        System.out.println("💡 Claim severity after triage = " + claim.getSeverity());

        // Save updated claim
        return claimRepository.save(claim);
    }

    public Claim getClaim(Long id) {
        return claimRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Claim not found: " + id));
    }

    public List<Claim> listClaims() {
        return claimRepository.findAll();
    }
}