package org.example.task;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 所有 Spring 定时任务集中在这个类，使用 {@link Scheduled} 触发。
 */
@Component
@ConditionalOnProperty(prefix = "shuiwen.schedule.user-sync", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ScheduledTasks {

    private static final Logger LOG = LoggerFactory.getLogger(ScheduledTasks.class);

    private final UserSyncJob userSyncJob;

    public ScheduledTasks(UserSyncJob userSyncJob) {
        this.userSyncJob = userSyncJob;
    }

    /**
     * 用户同步：cron 见 application.yml 的 shuiwen.schedule.user-sync.cron。
     */
    @Scheduled(cron = "${shuiwen.schedule.user-sync.cron}")
    public void syncUsers() {
        LOG.info("触发定时任务: {}", UserSyncJob.JOB_NAME);
        userSyncJob.execute();
    }
}
