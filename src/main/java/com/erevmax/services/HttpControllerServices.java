package com.erevmax.services;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.Executors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

import com.erevmax.model.ShopRequestInfo;

//@Consumes({"text/xml", "application/xml", "application/json"})
//@Produces({"text/xml", "application/xml", "application/json"})

@Service
public class HttpControllerServices {
	private static final Logger logger = LogManager.getLogger(HttpControllerServices.class);
	private final HttpRequestService httpRequestService;
	private final BatchThreadConfigService batchThreadConfigService;

	public HttpControllerServices(HttpRequestService httpRequestService,
			BatchThreadConfigService batchThreadConfigService) {
		this.httpRequestService = httpRequestService;
		this.batchThreadConfigService = batchThreadConfigService;
	}

    //@GET
    //@Path("/get")
    //@Produces({"text/xml", "application/xml", "application/json"})
    public String doShop(ShopRequestInfo rqInfo) {
    	logger.info(" ========================= HttpControllerServices ========================== ");
    	if (rqInfo == null || rqInfo.getUrl() == null || rqInfo.getUrl().isBlank()) {
    		throw new IllegalArgumentException("rq_info.url is required");
    	}

    	String httpUrl = rqInfo.getUrl();
    	logger.info(" == httpUrl ========================== {}", httpUrl);

		try {
			HttpResponse<String> response = httpRequestService.sendRequest(httpUrl, rqInfo);
			logger.info("Status : {}", response.statusCode());
			return response.body();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			logger.error("Exception while calling {}", httpUrl, e);
			throw new RuntimeException("Failed to fetch URL: " + httpUrl, e);
		} catch (IOException e) {
			logger.error("Exception while calling {}", httpUrl, e);
			throw new RuntimeException("Failed to fetch URL: " + httpUrl, e);
		}
    }

    public List<Map<String, Object>> doShopBatch(ShopRequestInfo rqInfo) {
    	if (rqInfo == null || rqInfo.getUrls() == null || rqInfo.getUrls().isEmpty()) {
    		throw new IllegalArgumentException("rq_info.urls is required for batch mode");
    	}

    	List<String> urls = rqInfo.getUrls().stream()
    			.filter(url -> url != null && !url.isBlank())
    			.toList();

    	if (urls.isEmpty()) {
    		throw new IllegalArgumentException("rq_info.urls must contain at least one non-empty URL");
    	}

    	int threadPoolSize = batchThreadConfigService.resolveThreadPoolSize(urls.size());
    	try (ExecutorService executor = Executors.newFixedThreadPool(threadPoolSize)) {
    		int queuedRequests = Math.max(0, urls.size() - threadPoolSize);
    		logger.info("Batch executor thread pool size: {}, total requests: {}, queued requests: {}",
    				threadPoolSize, urls.size(), queuedRequests);
    		List<Callable<Map<String, Object>>> tasks = new ArrayList<>();
    		for (String url : urls) {
    			tasks.add(() -> fetchOne(url, rqInfo));
    		}

    		List<Future<Map<String, Object>>> futures = executor.invokeAll(tasks);
    		List<Map<String, Object>> results = new ArrayList<>(futures.size());
    		for (Future<Map<String, Object>> future : futures) {
    			results.add(future.get());
    		}
    		return results;
    	} catch (InterruptedException e) {
    		Thread.currentThread().interrupt();
    		logger.error("Batch request interrupted", e);
    		throw new RuntimeException("Batch request interrupted", e);
    	} catch (Exception e) {
    		logger.error("Batch request failed", e);
    		throw new RuntimeException("Batch request failed", e);
    	}
    }

    private Map<String, Object> fetchOne(String url, ShopRequestInfo rqInfo) {
    	Map<String, Object> result = new LinkedHashMap<>();
    	result.put("url", url);
    	try {
    		HttpResponse<String> response = httpRequestService.sendRequest(url, rqInfo);
    		result.put("status", response.statusCode());
    		result.put("body", response.body());
    		result.put("thread", Thread.currentThread().toString());
    	} catch (Exception e) {
    		result.put("error", e.getMessage());
    	}
    	return result;
    }
}




