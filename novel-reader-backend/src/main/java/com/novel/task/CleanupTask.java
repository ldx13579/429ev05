package com.novel.task;

import com.novel.service.DownloadPackageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CleanupTask {
    
    private final DownloadPackageService downloadPackageService;
    
    @Scheduled(cron = "0 0 * * * ?")
    public void cleanupExpiredDownloadPackages() {
        log.info("开始执行过期下载包清理任务");
        try {
            downloadPackageService.cleanupExpiredPackages();
            log.info("过期下载包清理任务执行完成");
        } catch (Exception e) {
            log.error("过期下载包清理任务执行失败", e);
        }
    }
}
