package com.jobs.job.ai;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class OpenAiClient {

    private static final String OPENAI_URL =
            "https://api.openai.com/v1/chat/completions";

    private static final MediaType JSON =
            MediaType.get("application/json; charset=utf-8");

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.model:gpt-4.1-mini}")
    private String model;

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    private final OkHttpClient client =
            new OkHttpClient.Builder()
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .callTimeout(90, TimeUnit.SECONDS)
                    .build();

    public String call(String prompt) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OpenAI API key is missing"
            );
        }

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "Prompt cannot be empty"
            );
        }

        log.info("Calling OpenAI using model={}", model);

        Map<String, Object> requestPayload = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                ),
                "temperature", 0.1
        );

        String requestJson =
                objectMapper.writeValueAsString(requestPayload);

        RequestBody requestBody =
                RequestBody.create(requestJson, JSON);

        Request request = new Request.Builder()
                .url(OPENAI_URL)
                .header(
                        "Authorization",
                        "Bearer " + apiKey.trim()
                )
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build();

        try (Response response =
                     client.newCall(request).execute()) {

            if (!response.isSuccessful()) {

                log.error(
                        "OpenAI request failed. Status={}, requestId={}",
                        response.code(),
                        response.header("x-request-id")
                );

                handleError(response.code());
            }

            ResponseBody responseBody = response.body();

            if (responseBody == null) {
                throw new IllegalStateException(
                        "OpenAI returned an empty response"
                );
            }

            String responseString = responseBody.string();

            JsonNode root =
                    objectMapper.readTree(responseString);

            String content = root
                    .path("choices")
                    .path(0)
                    .path("message")
                    .path("content")
                    .asText("")
                    .trim();

            if (content.isBlank()) {
                throw new IllegalStateException(
                        "OpenAI returned empty content"
                );
            }

            log.info("OpenAI response received successfully");

            JsonNode usage = root.path("usage");

            log.debug(
                    "Token usage: input={}, output={}, total={}",
                    usage.path("prompt_tokens").asInt(),
                    usage.path("completion_tokens").asInt(),
                    usage.path("total_tokens").asInt()
            );

            return content;

        } catch (IOException e) {

            log.error("OpenAI connection failed", e);

            throw new IllegalStateException(
                    "Unable to connect to OpenAI", e
            );
        }
    }

    private void handleError(int statusCode) {

        switch (statusCode) {

            case 400 -> throw new IllegalStateException(
                    "Invalid OpenAI request"
            );

            case 401 -> throw new IllegalStateException(
                    "Invalid OpenAI API key. Check OPENAI_API_KEY"
            );

            case 403 -> throw new IllegalStateException(
                    "OpenAI access denied"
            );

            case 404 -> throw new IllegalStateException(
                    "OpenAI model or endpoint unavailable"
            );

            case 429 -> throw new IllegalStateException(
                    "OpenAI rate limit or quota exceeded"
            );

            case 500, 502, 503, 504 ->
                    throw new IllegalStateException(
                            "OpenAI server temporarily unavailable"
                    );

            default -> throw new IllegalStateException(
                    "OpenAI request failed: " + statusCode
            );
        }
    }
}