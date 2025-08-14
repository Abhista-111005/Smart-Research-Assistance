package com.research.assistance;


import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Slf4j
@Service
public class ResearchService {
    @Value("${gemini.api.url}")
    private String geminiApiUrl;
    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;
    private final ObjectMapper objectmapper;

    public ResearchService(WebClient.Builder webclientBuilder,ObjectMapper objectMapper) {
        this.webClient = webclientBuilder.build();
        this.objectmapper = objectMapper;
    }

    public String processContent(ResearchRequest request) {
        //Build the prompt
        String prompt = buildPrompt(request);

        //Query the AI Model API
        Map<String,Object> requestBody = Map.of(
                "contents",new Object[] {
                        Map.of("parts",new Object[] {
                                Map.of("text",prompt)
                        })
                }
        );

        String response = webClient.post()
                .uri(geminiApiUrl+geminiApiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        //Parse the response
        //Return response

        return extractTextFromresponse(response);
    }

    private String extractTextFromresponse(String response) {

        try {
                    GeminiResponse geminiResponse = objectmapper.readValue(response, GeminiResponse.class);
                    if(geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                        GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);

                        if(firstCandidate.getContent() != null && firstCandidate.getContent().getParts() != null &&
                         !firstCandidate.getContent().getParts().isEmpty()) {
                            return firstCandidate.getContent().getParts().get(0).getText();
                        }

                    }
                    return "No Content found in response";
        } catch (Exception e) {
            return "Error Parsing:  " + e.getMessage();
        }

    }


    private String buildPrompt(ResearchRequest request) {

        StringBuilder prompt = new StringBuilder();
        switch (request.getOperation()) {
            case "summarize":
                prompt.append("Provide a clear and concise summary of the following text in few sentences:\n\n");
                break;
            case "suggest":
                prompt.append("Based ont he following content: suggest related topics and further  reading. Format the response with clear heading and bullet point:\n\n");
                break;
            default:
                throw new IllegalArgumentException("Unknown Operation: "+request.getOperation());

        }
        prompt.append(request.getContent());
        return prompt.toString();
    }
}
