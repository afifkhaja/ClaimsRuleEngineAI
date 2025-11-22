package com.example.claims.model;

import com.example.claims.model.Decision;
import com.example.claims.model.Severity;

public class LlmTriageResult {

	private Severity severity;
	private Decision decision;
	private String rationale;

	// Getters and Setters
	
	public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public Decision getDecision() {
        return decision;
    }

    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    // toString
    
	@Override
	public String toString() {
		return "LlmTriageResult [rationale=" + rationale + "]";
	}
    
}