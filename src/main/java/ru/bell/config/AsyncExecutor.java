package ru.bell.config;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class AsyncExecutor {

    // один поток для записи, чтобы не было гонки при сохранении в 1 файл
    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();

    public static <T> Future<T> submitIO(Callable<T> task) {
        return IO_POOL.submit(task);
    }

    // Пул дял бизнес-заадч (платежи и т.п.)
    public static final ExecutorService WORK_POOL = Executors.newFixedThreadPool(2);

    private AsyncExecutor() {

    }

    public static void submitIo(Runnable task) {
        IO_POOL.submit(task);
    }

    public static void submitWork(Runnable task) {
        WORK_POOL.submit(task);
    }

    public static <T> Future<T> submitWork(Callable<T> task) {
        return WORK_POOL.submit(task);
    }

    public static void shutdown() {
        IO_POOL.shutdown();
        WORK_POOL.shutdown();
    }




}
