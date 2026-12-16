package com.hush.focus.data.repo;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One background thread per repository; daemon so tests and tools can exit.
 */
final class RepoExecutors {

    private RepoExecutors() {
    }



    /**
     * Single thread.
     *
     * @return the resulting value
     */
    static ExecutorService singleThread() {
        return Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "hush-repo");
            thread.setDaemon(true);
            return thread;
        });
    }
}
