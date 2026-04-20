package com.erevmax.services;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import com.erevmax.model.ShopRequestInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class HttpRequestService {
	private static final Logger logger = LogManager.getLogger(HttpRequestService.class);
	private static final ObjectMapper objectMapper = new ObjectMapper();
	private final HttpClient client = HttpClient.newHttpClient();

	public HttpResponse<String> sendRequest(String url, ShopRequestInfo rqInfo) throws IOException, InterruptedException {
		HttpRequest.Builder builder = HttpRequest.newBuilder()
				.uri(URI.create(url));

		if (rqInfo != null) {
			applyHeaders(builder, rqInfo.getHeaders());
			applyUserAgent(builder, rqInfo.getUserAgent());
			applyTimeout(builder, rqInfo.getAdditionalParameters());
			applyHttpMethod(builder, rqInfo.getMethod(), rqInfo.getBody(), rqInfo.getHeaders());
		} else {
			builder.GET();
		}

		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private void applyUserAgent(HttpRequest.Builder builder, String userAgent) {
		if (userAgent != null && !userAgent.isBlank()) {
			builder.header("User-Agent", userAgent);
		}
	}

	private void applyHeaders(HttpRequest.Builder builder, Map<String, String> headers) {
		if (headers == null || headers.isEmpty()) {
			return;
		}

		for (Map.Entry<String, String> entry : headers.entrySet()) {
			String name = entry.getKey();
			String value = entry.getValue();
			if (name == null || name.isBlank() || value == null || value.isBlank()) {
				continue;
			}
			builder.header(name, value);
		}
	}

	private void applyTimeout(HttpRequest.Builder builder, Map<String, Object> additionalParameters) {
		if (additionalParameters == null || additionalParameters.isEmpty()) {
			return;
		}

		Object timeoutValue = additionalParameters.get("timeout-ms");
		if (timeoutValue == null) {
			return;
		}

		try {
			long timeoutMillis = Long.parseLong(String.valueOf(timeoutValue).trim());
			if (timeoutMillis > 0) {
				builder.timeout(Duration.ofMillis(timeoutMillis));
			}
		} catch (Exception e) {
			logger.warn("Ignoring invalid timeout-ms value: {}", timeoutValue);
		}
	}

	private void applyHttpMethod(HttpRequest.Builder builder, String method, Object body, Map<String, String> headers) {
		String resolvedMethod = method == null || method.isBlank()
				? "GET"
				: method.trim().toUpperCase(Locale.ROOT);

		switch (resolvedMethod) {
		case "GET":
			builder.GET();
			break;
		case "POST":
			if (body == null) {
				builder.POST(HttpRequest.BodyPublishers.noBody());
			} else {
				String declaredContentType = getHeaderValueIgnoreCase(headers, "Content-Type");
				String requestBody = buildRequestBody(body, declaredContentType);
				if (declaredContentType == null || declaredContentType.isBlank()) {
					builder.setHeader("Content-Type", inferContentType(body, requestBody));
				}
				builder.POST(HttpRequest.BodyPublishers.ofString(requestBody));
			}
			break;
		default:
			throw new IllegalArgumentException("Unsupported method: " + resolvedMethod + ". Allowed: GET, POST");
		}
	}

	private String getHeaderValueIgnoreCase(Map<String, String> headers, String key) {
		if (headers == null || headers.isEmpty() || key == null || key.isBlank()) {
			return null;
		}

		for (Map.Entry<String, String> entry : headers.entrySet()) {
			String name = entry.getKey();
			if (name != null && name.trim().equalsIgnoreCase(key)) {
				return entry.getValue();
			}
		}
		return null;
	}

	private String buildRequestBody(Object body, String declaredContentType) {
		if (body instanceof String textBody) {
			return textBody;
		}
		if (body instanceof CharSequence charSequence) {
			return charSequence.toString();
		}
		if (declaredContentType != null) {
			String normalized = declaredContentType.toLowerCase(Locale.ROOT);
			if (normalized.contains("xml") || normalized.contains("text/")) {
				return String.valueOf(body);
			}
		}

		try {
			return objectMapper.writeValueAsString(body);
		} catch (JsonProcessingException e) {
			logger.warn("Falling back to toString() for request body. Could not serialize as JSON.", e);
			return String.valueOf(body);
		}
	}

	private String inferContentType(Object originalBody, String resolvedBody) {
		if (!(originalBody instanceof CharSequence)) {
			return "application/json";
		}

		String trimmed = resolvedBody == null ? "" : resolvedBody.trim();
		if (trimmed.isEmpty()) {
			return "text/plain";
		}
		if (looksLikeJson(trimmed)) {
			return "application/json";
		}
		if (looksLikeXml(trimmed)) {
			return "application/xml";
		}
		return "text/plain";
	}

	private boolean looksLikeJson(String value) {
		return (value.startsWith("{") && value.endsWith("}"))
				|| (value.startsWith("[") && value.endsWith("]"));
	}

	private boolean looksLikeXml(String value) {
		return value.startsWith("<") && value.endsWith(">");
	}
}
