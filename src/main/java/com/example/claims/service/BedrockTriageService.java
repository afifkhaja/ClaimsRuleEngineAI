package com.example.claims.service;

import com.example.claims.model.Decision;
import com.example.claims.model.LlmTriageResult;
import com.example.claims.model.Severity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;

import java.nio.charset.StandardCharsets;

@Service
public class BedrockTriageService {

    private final BedrockRuntimeClient bedrockClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Use a Llama 3.2 Instruct inference profile ID that exists in your account
    private static final String MODEL_ID = "us.meta.llama3-2-3b-instruct-v1:0";

    public BedrockTriageService(BedrockRuntimeClient bedrockClient) {
        this.bedrockClient = bedrockClient;
    }

    public LlmTriageResult triage(String claimDescription) {
        try {
            String requestJson = buildRequestJson(claimDescription);

            InvokeModelRequest request = InvokeModelRequest.builder()
                    .modelId(MODEL_ID)
                    .contentType("application/json")
                    .accept("application/json")
                    .body(SdkBytes.fromString(requestJson, StandardCharsets.UTF_8))
                    .build();

            InvokeModelResponse response = bedrockClient.invokeModel(request);
            String responseBody = response.body().asString(StandardCharsets.UTF_8);

            return parseResponse(responseBody);

        } catch (Exception e) {
            e.printStackTrace();

            // Safe fallback so your API still returns a valid decision
            LlmTriageResult fallback = new LlmTriageResult();
            fallback.setSeverity(Severity.MEDIUM);
            fallback.setDecision(Decision.NEEDS_REVIEW);
            fallback.setRationale("Fallback decision due to error calling Bedrock (Llama): " + e.getMessage());
            return fallback;
        }
    }

    private String buildRequestJson(String claimDescription) throws Exception {
        String prompt = """
                You are an insurance claim triage engine for auto insurance.

                Your job:
                - Read the claim description.
                - Decide a severity and a decision.
                - Explain your reasoning briefly.
                - Return ONLY a JSON object with exactly these keys:
                  {
                    "severity": "LOW" | "MEDIUM" | "HIGH",
                    "decision": "APPROVED" | "NEEDS_REVIEW" | "REJECTED",
                    "rationale": "<2-5 sentence explanation>"
                  }

                Triage rules (very important):
                - Any mention of injuries, medical treatment, or possible fraud -> usually HIGH severity, decision NEEDS_REVIEW or REJECTED.
                - Minor property damage, clear description, no injuries -> usually LOW severity, decision APPROVED.
                - Animal collisions (e.g. hitting a deer) with significant or "badly" damaged vehicle -> at least MEDIUM severity and decision NEEDS_REVIEW.
                - If the description is unclear, incomplete, or ambiguous -> decision NEEDS_REVIEW.

                You MUST always include all three keys: severity, decision, rationale.
                Do NOT include any text outside that JSON object.
                Do NOT wrap the JSON in backticks or a code block.

                Examples:

                Claim: "I bumped another car at 5 mph in a parking lot. Small scratch on my bumper, no injuries."
                Response:
                {
                  "severity": "LOW",
                  "decision": "APPROVED",
                  "rationale": "Very low-speed impact with minimal damage and no injuries, so it is safe to approve."
                }

                Claim: "My car hit a deer on the highway and the front end is badly damaged."
                Response:
                {
                  "severity": "MEDIUM",
                  "decision": "NEEDS_REVIEW",
                  "rationale": "Severe vehicle damage from an animal collision requires further review to verify repair estimates and coverage details."
                }

                Claim: "There was an accident, I'm not sure what happened, maybe someone is hurt."
                Response:
                {
                  "severity": "HIGH",
                  "decision": "NEEDS_REVIEW",
                  "rationale": "Possible injuries and unclear circumstances require high severity and manual review."
                }

                Now triage this claim and respond ONLY with the JSON object:

                Claim: """ + claimDescription;

        var root = objectMapper.createObjectNode();
        root.put("prompt", prompt);
        root.put("max_gen_len", 512);
        root.put("temperature", 0.1);
        root.put("top_p", 0.9);

        return objectMapper.writeValueAsString(root);
    }

    // Parse Llama response: { "generation": "{...JSON...}", ... }
    private LlmTriageResult parseResponse(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);

        JsonNode generationNode = root.get("generation");
        if (generationNode == null || generationNode.isNull()) {
            throw new RuntimeException("Unexpected LLM response format: no 'generation' field");
        }

        String generationText = generationNode.asText();

        // DEBUG: see exactly what the model returned
        System.out.println("RAW LLM OUTPUT: " + generationText);

        JsonNode resultJson;

        try {
            // First try: assume the entire string is pure JSON
            resultJson = objectMapper.readTree(generationText);
        } catch (Exception e) {
            // Second try: extract the first {...} block from the text
            int start = generationText.indexOf('{');
            int end   = generationText.lastIndexOf('}');
            if (start == -1 || end == -1 || end <= start) {
                throw new RuntimeException(
                        "LLM response did not contain a JSON object: " + generationText, e);
            }

            String jsonPart = generationText.substring(start, end + 1);
            System.out.println("Extracted JSON part: " + jsonPart);
            resultJson = objectMapper.readTree(jsonPart);
        }

        String severityStr  = resultJson.has("severity")  ? resultJson.get("severity").asText()  : null;
        String decisionStr  = resultJson.has("decision")  ? resultJson.get("decision").asText()  : null;
        String rationaleStr = resultJson.has("rationale") ? resultJson.get("rationale").asText() : null;

        System.out.println("Parsed severity  = " + severityStr);
        System.out.println("Parsed decision  = " + decisionStr);
        System.out.println("Parsed rationale = " + rationaleStr);

        LlmTriageResult result = new LlmTriageResult();

        // Always set severity with a default
        if (severityStr != null && !severityStr.isBlank()) {
            result.setSeverity(Severity.valueOf(severityStr.toUpperCase()));
        } else if (decisionStr != null) {
            switch (decisionStr.toUpperCase()) {
                case "APPROVE", "APPROVED" -> result.setSeverity(Severity.LOW);
                case "REJECT", "REJECTED"  -> result.setSeverity(Severity.HIGH);
                default                    -> result.setSeverity(Severity.MEDIUM);
            }
        } else {
            result.setSeverity(Severity.MEDIUM);
        }

        if (decisionStr != null && !decisionStr.isBlank()) {
            result.setDecision(Decision.valueOf(decisionStr.toUpperCase()));
        } else {
            result.setDecision(Decision.NEEDS_REVIEW);
        }

        result.setRationale(rationaleStr != null ? rationaleStr : "No rationale returned by model.");

        return result;
    }

}