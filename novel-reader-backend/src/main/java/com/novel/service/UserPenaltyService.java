package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.entity.ScreenshotTrace;
import com.novel.entity.UserPenalty;
import com.novel.mapper.ScreenshotTraceMapper;
import com.novel.mapper.UserPenaltyMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserPenaltyService {
    
    private final UserPenaltyMapper userPenaltyMapper;
    private final ScreenshotTraceMapper screenshotTraceMapper;
    
    private static final int REPORT_THRESHOLD = 3;
    
    @Transactional(rollbackFor = Exception.class)
    public UserPenalty checkAndApplyPenalty(Long traceId) {
        ScreenshotTrace trace = screenshotTraceMapper.selectById(traceId);
        if (trace == null) {
            return null;
        }
        
        if (trace.getReportCount() == null || trace.getReportCount() < REPORT_THRESHOLD) {
            return null;
        }
        
        UserPenalty activePenalty = userPenaltyMapper.selectOne(
                new LambdaQueryWrapper<UserPenalty>()
                        .eq(UserPenalty::getUserId, trace.getUserId())
                        .eq(UserPenalty::getStatus, 1)
                        .gt(UserPenalty::getEndTime, LocalDateTime.now())
        );
        
        if (activePenalty != null) {
            return activePenalty;
        }
        
        return applyPenalty(trace.getUserId(), "截图传播盗版内容被举报" + trace.getReportCount() + "次", trace.getTraceId());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public UserPenalty applyPenalty(Long userId, String reason, String traceId) {
        int penaltyLevel = calculatePenaltyLevel(userId);
        
        UserPenalty penalty = new UserPenalty();
        penalty.setUserId(userId);
        penalty.setReason(reason + " (追踪ID: " + traceId + ")");
        penalty.setPenaltyType(1);
        penalty.setPenaltyLevel(penaltyLevel);
        penalty.setStartTime(LocalDateTime.now());
        
        int days = getPenaltyDays(penaltyLevel);
        penalty.setEndTime(LocalDateTime.now().plusDays(days));
        penalty.setStatus(1);
        
        userPenaltyMapper.insert(penalty);
        
        log.warn("用户 {} 被处罚: level={}, days={}, reason={}", userId, penaltyLevel, days, reason);
        
        return penalty;
    }
    
    private int calculatePenaltyLevel(Long userId) {
        LambdaQueryWrapper<UserPenalty> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserPenalty::getUserId, userId)
                .orderByDesc(UserPenalty::getCreateTime)
                .last("LIMIT 5");
        
        List<UserPenalty> history = userPenaltyMapper.selectList(wrapper);
        
        int level = 1;
        for (UserPenalty p : history) {
            if (p.getEndTime() != null && p.getEndTime().isAfter(LocalDateTime.now().minusDays(90))) {
                level++;
            }
        }
        
        return Math.min(level, 5);
    }
    
    private int getPenaltyDays(int level) {
        return switch (level) {
            case 1 -> 3;
            case 2 -> 7;
            case 3 -> 15;
            case 4 -> 30;
            case 5 -> 90;
            default -> 7;
        };
    }
    
    public boolean isUserPenalized(Long userId) {
        if (userId == null) {
            return false;
        }
        
        UserPenalty activePenalty = userPenaltyMapper.selectOne(
                new LambdaQueryWrapper<UserPenalty>()
                        .eq(UserPenalty::getUserId, userId)
                        .eq(UserPenalty::getStatus, 1)
                        .gt(UserPenalty::getEndTime, LocalDateTime.now())
        );
        
        return activePenalty != null;
    }
    
    public UserPenalty getCurrentPenalty(Long userId) {
        if (userId == null) {
            return null;
        }
        
        return userPenaltyMapper.selectOne(
                new LambdaQueryWrapper<UserPenalty>()
                        .eq(UserPenalty::getUserId, userId)
                        .eq(UserPenalty::getStatus, 1)
                        .gt(UserPenalty::getEndTime, LocalDateTime.now())
        );
    }
    
    public List<UserPenalty> getUserPenaltyHistory(Long userId) {
        if (userId == null) {
            return List.of();
        }
        
        LambdaQueryWrapper<UserPenalty> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserPenalty::getUserId, userId)
                .orderByDesc(UserPenalty::getCreateTime);
        
        return userPenaltyMapper.selectList(wrapper);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void revokePenalty(Long penaltyId, String reason) {
        UserPenalty penalty = userPenaltyMapper.selectById(penaltyId);
        if (penalty == null) {
            throw new RuntimeException("处罚记录不存在");
        }
        
        penalty.setStatus(0);
        userPenaltyMapper.updateById(penalty);
        
        log.info("处罚已撤销: penaltyId={}, reason={}", penaltyId, reason);
    }
}
