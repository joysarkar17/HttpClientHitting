package com.erevmax.controller;

import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.erevmax.model.RequestWrapper;
import com.erevmax.model.ShopRequestInfo;
import com.erevmax.services.HttpControllerServices;

@RestController
@RequestMapping("/api")
public class HttpController {

    private static final Logger logger = LogManager.getLogger(HttpController.class);
    
    @Autowired
    private HttpControllerServices httpControllerServices;

    @GetMapping("/hello")
    public ResponseEntity<String> hello() {
        logger.info("GET /api/hello called");
        return ResponseEntity.ok("Hello Joy!");
    }

    @PostMapping("/data")
    public ResponseEntity<?> postData(@RequestBody RequestWrapper body) {
        if (body == null || body.getRqInfo() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "rq_info is required"));
        }

        ShopRequestInfo rqInfo = body.getRqInfo();

        if (rqInfo.getUrls() != null && !rqInfo.getUrls().isEmpty()) {
            logger.info("Batch request with {} URLs", rqInfo.getUrls().size());
            List<Map<String, Object>> response = httpControllerServices.doShopBatch(rqInfo);
            return ResponseEntity.ok(Map.of("results", response));
        }

        if (rqInfo.getUrl() == null || rqInfo.getUrl().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "rq_info.url or rq_info.urls is required"));
        }

        logger.info("url > {}", rqInfo.getUrl());
        String response = httpControllerServices.doShop(rqInfo);
        return ResponseEntity.ok(response);
    }
}
