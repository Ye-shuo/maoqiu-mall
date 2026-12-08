package com.haina.mall.task;

import com.haina.mall.service.PetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每天 09:00 扫描 7 天内到期的疫苗/驱虫记录，生成提醒并发送邮件
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ReminderTask {

    private final PetService petService;

    @Scheduled(cron = "0 0 9 * * ?")
    public void scan() {
        try {
            petService.generateReminders();
        } catch (Exception e) {
            log.error("疫苗提醒任务执行失败", e);
        }
    }
}
