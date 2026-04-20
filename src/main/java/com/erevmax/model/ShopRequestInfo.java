package com.erevmax.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;

public class ShopRequestInfo {
    @JsonProperty("url")
    private String url;

    @JsonProperty("urls")
    private List<String> urls;

    @JsonProperty("user-agent")
    private String userAgent;

    @JsonProperty("headers")
    private Map<String, String> headers;

    @JsonProperty("method")
    private String method;

    @JsonProperty("body")
    private Object body;

    private final Map<String, Object> additionalParameters = new LinkedHashMap<>();

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public List<String> getUrls() {
        return urls;
    }

    public void setUrls(List<String> urls) {
        this.urls = urls;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public Object getBody() {
        return body;
    }

    public void setBody(Object body) {
        this.body = body;
    }

    public Map<String, Object> getAdditionalParameters() {
        return additionalParameters;
    }

    @JsonAnySetter
    public void setAdditionalParameter(String key, Object value) {
        additionalParameters.put(key, value);
    }
}
