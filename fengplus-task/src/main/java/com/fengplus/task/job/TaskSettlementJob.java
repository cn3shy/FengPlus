package com.fengplus.task.job;

import com.fengplus.task.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TaskSettlementJob {

    private static final Logger LOGGER = LoggerFactory.getLogger(TaskSettlementJob.class);

    private final TaskService taskService;

    public TaskSettlementJob(TaskService taskService) {
        this.taskService = taskService;
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Shanghai")
    public void settleDailyTasks() {
        runSettlement("定时结算");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void settleMissedTasks() {
        runSettlement("启动补结算");
    }

    private void runSettlement(String trigger) {
        try {
            taskService.settleDailyTasks();
        } catch (RuntimeException exception) {
            LOGGER.error("每日任务{}失败", trigger, exception);
        }
    }
}
