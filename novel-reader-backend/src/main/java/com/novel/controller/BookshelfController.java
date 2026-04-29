package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.entity.Novel;
import com.novel.entity.ReadingHistory;
import com.novel.service.BookshelfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "书架管理", description = "个人书架相关接口")
@RestController
@RequestMapping("/bookshelf")
@RequiredArgsConstructor
public class BookshelfController {
    
    private final BookshelfService bookshelfService;
    
    @Operation(summary = "添加收藏")
    @PostMapping("/collection/{novelId}")
    public Result<Void> addCollection(@PathVariable Long novelId) {
        bookshelfService.addCollection(novelId);
        return Result.success();
    }
    
    @Operation(summary = "取消收藏")
    @DeleteMapping("/collection/{novelId}")
    public Result<Void> removeCollection(@PathVariable Long novelId) {
        bookshelfService.removeCollection(novelId);
        return Result.success();
    }
    
    @Operation(summary = "检查是否已收藏")
    @GetMapping("/collection/check/{novelId}")
    public Result<Boolean> isCollected(@PathVariable Long novelId) {
        boolean collected = bookshelfService.isCollected(novelId);
        return Result.success(collected);
    }
    
    @Operation(summary = "获取收藏列表")
    @GetMapping("/collection")
    public Result<PageResult<Novel>> getCollectionList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Novel> result = bookshelfService.getCollectionList(current, size);
        return Result.success(result);
    }
    
    @Operation(summary = "添加订阅")
    @PostMapping("/subscription/{novelId}")
    public Result<Void> addSubscription(@PathVariable Long novelId) {
        bookshelfService.addSubscription(novelId);
        return Result.success();
    }
    
    @Operation(summary = "取消订阅")
    @DeleteMapping("/subscription/{novelId}")
    public Result<Void> removeSubscription(@PathVariable Long novelId) {
        bookshelfService.removeSubscription(novelId);
        return Result.success();
    }
    
    @Operation(summary = "获取订阅列表")
    @GetMapping("/subscription")
    public Result<PageResult<Novel>> getSubscriptionList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Novel> result = bookshelfService.getSubscriptionList(current, size);
        return Result.success(result);
    }
    
    @Operation(summary = "保存阅读进度")
    @PostMapping("/reading-progress")
    public Result<Void> saveReadingProgress(
            @RequestParam Long novelId,
            @RequestParam Long chapterId,
            @RequestParam Integer chapterNum,
            @RequestParam(required = false, defaultValue = "0") Integer scrollPosition) {
        bookshelfService.saveReadingHistory(novelId, chapterId, chapterNum, scrollPosition);
        return Result.success();
    }
    
    @Operation(summary = "获取阅读进度")
    @GetMapping("/reading-progress/{novelId}")
    public Result<ReadingHistory> getReadingProgress(@PathVariable Long novelId) {
        ReadingHistory history = bookshelfService.getReadingHistory(novelId);
        return Result.success(history);
    }
    
    @Operation(summary = "获取阅读历史")
    @GetMapping("/reading-history")
    public Result<PageResult<Novel>> getReadingHistory(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Novel> result = bookshelfService.getReadingHistoryList(current, size);
        return Result.success(result);
    }
}
