package com.novel.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.novel.dto.RankingVO;
import com.novel.entity.DailyStatistics;
import com.novel.entity.Novel;
import com.novel.entity.User;
import com.novel.enums.NovelStatusEnum;
import com.novel.mapper.DailyStatisticsMapper;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RankingService {
    
    private final NovelMapper novelMapper;
    private final DailyStatisticsMapper dailyStatisticsMapper;
    private final UserMapper userMapper;
    
    public List<RankingVO> getClickRanking(String period, Integer limit) {
        LocalDate startDate = getStartDate(period);
        LocalDate endDate = LocalDate.now();
        
        Map<Long, Long> novelClicks = new HashMap<>();
        
        if (startDate != null) {
            LambdaQueryWrapper<DailyStatistics> wrapper = new LambdaQueryWrapper<>();
            wrapper.between(DailyStatistics::getStatisticsDate, startDate, endDate);
            List<DailyStatistics> statistics = dailyStatisticsMapper.selectList(wrapper);
            
            for (DailyStatistics stat : statistics) {
                novelClicks.merge(stat.getNovelId(), stat.getClickCount(), Long::sum);
            }
        }
        
        if (novelClicks.isEmpty()) {
            LambdaQueryWrapper<Novel> novelWrapper = new LambdaQueryWrapper<>();
            novelWrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                    .orderByDesc(Novel::getClickCount)
                    .last("LIMIT " + limit);
            List<Novel> novels = novelMapper.selectList(novelWrapper);
            
            return novels.stream()
                    .map(this::convertToRankingVO)
                    .collect(Collectors.toList());
        }
        
        List<Map.Entry<Long, Long>> sortedEntries = novelClicks.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
        
        List<Long> novelIds = sortedEntries.stream()
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        if (CollUtil.isEmpty(novelIds)) {
            return List.of();
        }
        
        List<Novel> novels = novelMapper.selectBatchIds(novelIds);
        Map<Long, Novel> novelMap = novels.stream()
                .collect(Collectors.toMap(Novel::getId, n -> n));
        
        List<RankingVO> result = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : sortedEntries) {
            Novel novel = novelMap.get(entry.getKey());
            if (novel != null) {
                RankingVO vo = convertToRankingVO(novel);
                vo.setRankingValue(entry.getValue());
                result.add(vo);
            }
        }
        
        return result;
    }
    
    public List<RankingVO> getCollectRanking(String period, Integer limit) {
        LocalDate startDate = getStartDate(period);
        
        LambdaQueryWrapper<Novel> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .orderByDesc(Novel::getCollectCount)
                .last("LIMIT " + limit);
        
        List<Novel> novels = novelMapper.selectList(wrapper);
        
        return novels.stream()
                .map(novel -> {
                    RankingVO vo = convertToRankingVO(novel);
                    vo.setRankingValue(novel.getCollectCount());
                    return vo;
                })
                .collect(Collectors.toList());
    }
    
    public List<RankingVO> getRewardRanking(String period, Integer limit) {
        LocalDate startDate = getStartDate(period);
        LocalDate endDate = LocalDate.now();
        
        Map<Long, BigDecimal> novelRewards = new HashMap<>();
        
        if (startDate != null) {
            LambdaQueryWrapper<DailyStatistics> wrapper = new LambdaQueryWrapper<>();
            wrapper.between(DailyStatistics::getStatisticsDate, startDate, endDate);
            List<DailyStatistics> statistics = dailyStatisticsMapper.selectList(wrapper);
            
            for (DailyStatistics stat : statistics) {
                novelRewards.merge(stat.getNovelId(), 
                        stat.getRewardAmount() != null ? stat.getRewardAmount() : BigDecimal.ZERO, 
                        BigDecimal::add);
            }
        }
        
        LambdaQueryWrapper<Novel> novelWrapper = new LambdaQueryWrapper<>();
        novelWrapper.in(Novel::getStatus, NovelStatusEnum.SERIALIZING.getCode(), NovelStatusEnum.COMPLETED.getCode())
                .last("LIMIT " + limit);
        List<Novel> allNovels = novelMapper.selectList(novelWrapper);
        
        if (novelRewards.isEmpty()) {
            return allNovels.stream()
                    .sorted(Comparator.comparing(Novel::getClickCount).reversed())
                    .limit(limit)
                    .map(this::convertToRankingVO)
                    .collect(Collectors.toList());
        }
        
        List<Map.Entry<Long, BigDecimal>> sortedEntries = novelRewards.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
        
        Map<Long, Novel> novelMap = allNovels.stream()
                .collect(Collectors.toMap(Novel::getId, n -> n));
        
        List<RankingVO> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : sortedEntries) {
            Novel novel = novelMap.get(entry.getKey());
            if (novel != null) {
                RankingVO vo = convertToRankingVO(novel);
                vo.setRankingValue(entry.getValue().longValue());
                result.add(vo);
            }
        }
        
        return result;
    }
    
    private LocalDate getStartDate(String period) {
        if (period == null) {
            return null;
        }
        
        return switch (period.toLowerCase()) {
            case "day" -> LocalDate.now();
            case "week" -> LocalDate.now().minusDays(7);
            case "month" -> LocalDate.now().minusDays(30);
            default -> null;
        };
    }
    
    private RankingVO convertToRankingVO(Novel novel) {
        RankingVO vo = new RankingVO();
        vo.setNovelId(novel.getId());
        vo.setNovelName(novel.getNovelName());
        vo.setCover(novel.getCover());
        vo.setCategoryId(novel.getCategoryId());
        vo.setCategoryName(novel.getCategoryName());
        vo.setDescription(novel.getDescription());
        vo.setClickCount(novel.getClickCount());
        vo.setCollectCount(novel.getCollectCount());
        vo.setSubscribeCount(novel.getSubscribeCount());
        vo.setScore(novel.getScore());
        
        if (novel.getAuthorId() != null) {
            User author = userMapper.selectById(novel.getAuthorId());
            if (author != null) {
                vo.setAuthorName(author.getNickname() != null ? author.getNickname() : author.getUsername());
            }
        }
        
        return vo;
    }
}
