package com.novel.controller;

import com.novel.common.Result;
import com.novel.dto.RankingVO;
import com.novel.entity.Novel;
import com.novel.service.RankingService;
import com.novel.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "推荐管理", description = "推荐相关接口")
@RestController
@RequestMapping("/recommend")
@RequiredArgsConstructor
public class RecommendationController {
    
    private final RecommendationService recommendationService;
    private final RankingService rankingService;
    
    @Operation(summary = "猜你喜欢")
    @GetMapping("/guess-you-like")
    public Result<List<Novel>> guessYouLike(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Novel> novels = recommendationService.guessYouLike(limit);
        return Result.success(novels);
    }
    
    @Operation(summary = "热门推荐")
    @GetMapping("/hot")
    public Result<List<Novel>> getHotNovels(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Novel> novels = recommendationService.getHotNovels(limit);
        return Result.success(novels);
    }
    
    @Operation(summary = "新书推荐")
    @GetMapping("/new")
    public Result<List<Novel>> getNewNovels(
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Novel> novels = recommendationService.getNewNovels(limit);
        return Result.success(novels);
    }
    
    @Operation(summary = "同类推荐")
    @GetMapping("/similar/{novelId}")
    public Result<List<Novel>> getSimilarNovels(
            @PathVariable Long novelId,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Novel> novels = recommendationService.getSimilarNovels(novelId, limit);
        return Result.success(novels);
    }
    
    @Operation(summary = "分类推荐")
    @GetMapping("/category/{categoryId}")
    public Result<List<Novel>> getRecommendByCategory(
            @PathVariable Long categoryId,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<Novel> novels = recommendationService.getRecommendByCategory(categoryId, limit);
        return Result.success(novels);
    }
}
