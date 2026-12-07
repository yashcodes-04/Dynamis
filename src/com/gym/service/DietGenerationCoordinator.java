/**
 * Date: 2026-12-07
 * Syllabus: Lectures 9-16 - Thread, Runnable, Thread Lifecycle, Synchronization,
 *           Shared Data, wait(), notify(), notifyAll() & Producer-Consumer coordination
 */
package com.gym.service;

import java.util.LinkedList;
import java.util.Queue;

public class DietGenerationCoordinator {

    private final Queue<Runnable> taskQueue = new LinkedList<>();
    private volatile boolean active = true;
    private final Thread workerThread;

    public DietGenerationCoordinator() {
        workerThread = new Thread(new Runnable() {
            @Override
            public void run() {
                consumeTasks();
            }
        }, "DietPlanner-WorkerThread");
        workerThread.setDaemon(true);
        workerThread.start();
    }

    /**
     * Producer method: enqueues a nutrition/database task and notifies the waiting consumer thread.
     */
    public synchronized void submitTask(Runnable task) {
        if (!active || task == null) {
            return;
        }
        taskQueue.offer(task);
        notifyAll();
    }

    /**
     * Consumer loop using guarded block with wait() until shared queue receives a task.
     */
    private void consumeTasks() {
        while (active) {
            Runnable nextTask = null;
            synchronized (this) {
                while (active && taskQueue.isEmpty()) {
                    try {
                        wait();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                if (!active) {
                    return;
                }
                nextTask = taskQueue.poll();
            }

            if (nextTask != null) {
                try {
                    nextTask.run();
                } catch (Exception ex) {
                    System.err.println("Diet worker task error: " + ex.getMessage());
                }
            }
        }
    }

    public synchronized void shutdown() {
        active = false;
        notifyAll();
    }
}
