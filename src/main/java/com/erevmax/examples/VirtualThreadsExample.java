package com.erevmax.examples;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class VirtualThreadsExample {

    public static void main(String[] args) throws Exception {
        int taskCount = 20;
        Instant start = Instant.now();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Callable<String>> tasks = new ArrayList<>();
            for (int i = 1; i <= taskCount; i++) {
                int taskId = i;
                tasks.add(() -> runBlockingStyleTask(taskId));
            }

            List<Future<String>> results = executor.invokeAll(tasks);
            for (Future<String> result : results) {
                System.out.println(result.get());
            }
        }

        long elapsedMs = Duration.between(start, Instant.now()).toMillis();
        System.out.println("Completed " + taskCount + " tasks in " + elapsedMs + " ms");
    }

    private static String runBlockingStyleTask(int taskId) throws InterruptedException {
        Thread.sleep(1000);
        return "Task " + taskId + " finished on " + Thread.currentThread();
    }
}
