package org.example.task;

import org.example.db.DemoUser;
import org.example.db.DemoUserDao;
import org.example.db.JobRunLogDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户同步业务：每轮按四步执行，任一步失败都会记日志并中止后续步骤。
 */
@Service
public class UserSyncJob {

    public static final String JOB_NAME = "user-sync-job";

    private static final Logger LOG = LoggerFactory.getLogger(UserSyncJob.class);

    private final DemoUserDao demoUserDao;
    private final JobRunLogDao jobRunLogDao;

    public UserSyncJob(DemoUserDao demoUserDao, JobRunLogDao jobRunLogDao) {
        this.demoUserDao = demoUserDao;
        this.jobRunLogDao = jobRunLogDao;
    }

    public void execute() {
        LocalDateTime startedAt = LocalDateTime.now();
        LOG.info("{} 开始, startedAt={}", JOB_NAME, startedAt);

        int synced = 0;
        try {
            // 步骤1：从数据库拉取待同步用户（连接失败、表不存在、SQL 错误都会在这里抛出）
            List<DemoUser> users = loadUsers();

            // 步骤2：校验业务数据（邮箱为空或格式非法则跳过该行）
            List<DemoUser> validUsers = validateUsers(users);

            // 步骤3：把校验通过的用户状态写回数据库（单条 UPDATE 失败会中断本轮）
            synced = persistSyncResult(validUsers);

            // 步骤4：落库任务执行日志（即使前面成功，这里失败也视为本轮失败）
            writeJobLog(true, synced, "同步成功, 处理 " + synced + " 条", startedAt);
            LOG.info("{} 完成, synced={}", JOB_NAME, synced);
        } catch (Exception e) {
            LOG.error("{} 执行失败", JOB_NAME, e);
            try {
                writeJobLog(false, synced, truncate(e.getMessage()), startedAt);
            } catch (Exception logError) {
                // 步骤4 本身失败时不能再抛，否则会盖住原始业务异常
                LOG.error("{} 写入 job_run_log 失败", JOB_NAME, logError);
            }
        }
    }

    /**
     * 步骤1：查询 demo_user。
     * 可能失败：MySQL 连不上、库未初始化、字段缺失。
     */
    private List<DemoUser> loadUsers() throws SQLException {
        LOG.info("步骤1/4 开始: 查询 demo_user");
        List<DemoUser> users = demoUserDao.findAll();
        if (users == null) {
            throw new IllegalStateException("查询结果为 null，数据访问层异常");
        }
        LOG.info("步骤1/4 成功: 查出 {} 条用户", users.size());
        return users;
    }

    /**
     * 步骤2：校验邮箱。
     * 可能失败：没有任何用户、有效用户为 0。
     */
    private List<DemoUser> validateUsers(List<DemoUser> users) {
        LOG.info("步骤2/4 开始: 校验用户邮箱");
        if (users.isEmpty()) {
            throw new IllegalStateException("没有可同步的用户");
        }
        List<DemoUser> valid = new ArrayList<>();
        List<String> invalidNames = new ArrayList<>();
        for (DemoUser user : users) {
            if (user.email() == null || !user.email().contains("@")) {
                invalidNames.add(user.username());
                LOG.warn("步骤2/4 发现无效邮箱: username={}, email={}", user.username(), user.email());
                continue;
            }
            valid.add(user);
        }
        if (valid.isEmpty()) {
            throw new IllegalStateException("全部用户校验失败: " + invalidNames);
        }
        if (!invalidNames.isEmpty()) {
            LOG.warn("步骤2/4 部分失败，已跳过: {}", invalidNames);
        }
        LOG.info("步骤2/4 成功: 有效用户 {} 条", valid.size());
        return valid;
    }

    /**
     * 步骤3：更新 status / last_sync_at。
     * 可能失败：主键不存在、连接中断、锁等待超时。
     */
    private int persistSyncResult(List<DemoUser> validUsers) throws SQLException {
        LOG.info("步骤3/4 开始: 回写同步状态");
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (DemoUser user : validUsers) {
            demoUserDao.updateSyncResult(user.id(), "SYNCED", now);
            count++;
            LOG.debug("已同步用户 id={}, username={}", user.id(), user.username());
        }
        LOG.info("步骤3/4 成功: 更新 {} 条", count);
        return count;
    }

    /**
     * 步骤4：写入 job_run_log。
     * 可能失败：日志表不存在、磁盘满、主键冲突。
     */
    private void writeJobLog(boolean success, int processedCount, String message, LocalDateTime startedAt)
            throws SQLException {
        LOG.info("步骤4/4 开始: 写入 job_run_log");
        jobRunLogDao.insert(JOB_NAME, success, processedCount, message, startedAt);
        LOG.info("步骤4/4 成功: success={}, processedCount={}", success, processedCount);
    }

    private static String truncate(String message) {
        if (message == null) {
            return "未知错误";
        }
        return message.length() <= 500 ? message : message.substring(0, 500);
    }
}
