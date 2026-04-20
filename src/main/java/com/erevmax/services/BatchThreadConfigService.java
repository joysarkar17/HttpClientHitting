package com.erevmax.services;

import java.io.IOException;
import java.util.Properties;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class BatchThreadConfigService {
	private static final Logger logger = LogManager.getLogger(BatchThreadConfigService.class);
	private static final int ABSOLUTE_MAX_BATCH_THREADS = 9;
	private static final int MIN_BATCH_THREADS = 1;
	private static final long CONFIG_RELOAD_CHECK_INTERVAL_MILLIS = 1000L;

	@Value("${http.batch.max-threads:9}")
	private int defaultConfiguredBatchThreads;

	@Value("classpath:httpClientHitting.properties")
	private Resource batchConfigResource;

	private final Object batchConfigReloadLock = new Object();
	private volatile long lastKnownConfigTimestamp = Long.MIN_VALUE;
	private volatile long lastConfigCheckAtMillis;
	private volatile int liveConfiguredBatchThreads = ABSOLUTE_MAX_BATCH_THREADS;
	private volatile boolean batchConfigInitialized;

	public int resolveThreadPoolSize(int requestCount) {
		int configuredBatchThreads = resolveConfiguredBatchThreads();
		int effectiveMaxThreads = Math.min(ABSOLUTE_MAX_BATCH_THREADS,
				Math.max(MIN_BATCH_THREADS, configuredBatchThreads));

		if (configuredBatchThreads != effectiveMaxThreads) {
			logger.warn("Configured http.batch.max-threads={} adjusted to {} (allowed range: {}-{})",
					configuredBatchThreads, effectiveMaxThreads, MIN_BATCH_THREADS, ABSOLUTE_MAX_BATCH_THREADS);
		}

		return Math.min(effectiveMaxThreads, requestCount);
	}

	private int resolveConfiguredBatchThreads() {
		if (!batchConfigInitialized) {
			synchronized (batchConfigReloadLock) {
				if (!batchConfigInitialized) {
					if (defaultConfiguredBatchThreads > 0) {
						liveConfiguredBatchThreads = defaultConfiguredBatchThreads;
					}
					batchConfigInitialized = true;
				}
			}
		}

		long now = System.currentTimeMillis();
		if (now - lastConfigCheckAtMillis < CONFIG_RELOAD_CHECK_INTERVAL_MILLIS && liveConfiguredBatchThreads > 0) {
			return liveConfiguredBatchThreads;
		}

		synchronized (batchConfigReloadLock) {
			now = System.currentTimeMillis();
			if (now - lastConfigCheckAtMillis < CONFIG_RELOAD_CHECK_INTERVAL_MILLIS && liveConfiguredBatchThreads > 0) {
				return liveConfiguredBatchThreads;
			}
			lastConfigCheckAtMillis = now;

			long currentTimestamp = resolveConfigLastModified();
			boolean timestampAvailable = currentTimestamp >= 0;
			if (timestampAvailable && currentTimestamp == lastKnownConfigTimestamp && liveConfiguredBatchThreads > 0) {
				return liveConfiguredBatchThreads;
			}

			Properties properties = new Properties();
			try (var input = batchConfigResource.getInputStream()) {
				properties.load(input);
				String configuredValue = properties.getProperty("http.batch.max-threads");
				if (configuredValue != null && !configuredValue.isBlank()) {
					liveConfiguredBatchThreads = Integer.parseInt(configuredValue.trim());
					if (timestampAvailable) {
						lastKnownConfigTimestamp = currentTimestamp;
					}
					logger.info("Reloaded http.batch.max-threads={}", liveConfiguredBatchThreads);
					return liveConfiguredBatchThreads;
				}

				liveConfiguredBatchThreads = defaultConfiguredBatchThreads;
				if (timestampAvailable) {
					lastKnownConfigTimestamp = currentTimestamp;
				}
				logger.warn("Property http.batch.max-threads was missing in properties file; using fallback={}",
						defaultConfiguredBatchThreads);
			} catch (Exception e) {
				logger.warn("Failed to reload http.batch.max-threads from {}. Keeping current value={}",
						batchConfigResource, liveConfiguredBatchThreads, e);
			}
		}

		return liveConfiguredBatchThreads;
	}

	private long resolveConfigLastModified() {
		try {
			return batchConfigResource.lastModified();
		} catch (IOException e) {
			// Some classpath resource types don't expose reliable timestamps.
			return -1L;
		}
	}
}
