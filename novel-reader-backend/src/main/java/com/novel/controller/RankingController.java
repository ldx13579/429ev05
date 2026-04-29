package com.novel.controller;

import com.novel.common.Result;
import com.novel.dto.RankingVO;
import com.novel.service.RankingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "排行榜", description = "排行榜相关接口")
@RestController
@RequestMapping("/ranking")
@RequiredArgsConstructor
public class RankingController {
    
    private final RankingService rankingService;
    
    @Operation(summary = "点击量排行榜")
    @GetMapping("/click")
    public Result<List<RankingVO>> getClickRanking(
            @RequestParam(required = false, defaultValue = "week") String period,
            @RequestParam(defaultValue = "20") Integer limit) {
        List<RankingVO> result = rankingService.getClickRanking(period, limit);
        return Result.success(result);
    }
    
    @Operation(summary = "收藏量排行榜")
    @GetMapping("/collect")
    public Result<List<RankingVO>> getCollectRanking(
            @RequestParam(required = false, defaultValue = "week") String period,
            @RequestParam(defaultValue = "20") Integer limit) {
        List<RankingVO> result = rankingService.getCollectRanking(period, limit);
        return Result.success(result);
    }
    
    @Operation(summary = "打赏排行榜")
    @GetMapping("/reward")
    public Result<List<RankingVO>> getRewardRanking(
            @RequestParam(required = false, defaultValue = "week") String period,
            @RequestParam(defaultValue = "20") Integer limit) {
        List<RankingVO> result = rankingService.getRewardRanking(period, limit);
        return Result.success(result);
    }
}
