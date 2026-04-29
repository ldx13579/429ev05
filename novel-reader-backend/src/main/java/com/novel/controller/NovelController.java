package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.dto.NovelDTO;
import com.novel.entity.Category;
import com.novel.entity.Novel;
import com.novel.service.NovelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "小说管理", description = "小说相关接口")
@RestController
@RequestMapping("/novel")
@RequiredArgsConstructor
public class NovelController {
    
    private final NovelService novelService;
    
    @Operation(summary = "创建小说")
    @PostMapping
    public Result<Long> createNovel(@Valid @RequestBody NovelDTO dto) {
        Long novelId = novelService.createNovel(dto);
        return Result.success(novelId);
    }
    
    @Operation(summary = "更新小说")
    @PutMapping
    public Result<Void> updateNovel(@Valid @RequestBody NovelDTO dto) {
        novelService.updateNovel(dto);
        return Result.success();
    }
    
    @Operation(summary = "提交审核")
    @PostMapping("/submit-review/{novelId}")
    public Result<Void> submitReview(@PathVariable Long novelId) {
        novelService.submitReview(novelId);
        return Result.success();
    }
    
    @Operation(summary = "审核通过")
    @PostMapping("/approve/{novelId}")
    public Result<Void> approveNovel(@PathVariable Long novelId) {
        novelService.approveNovel(novelId);
        return Result.success();
    }
    
    @Operation(summary = "审核拒绝")
    @PostMapping("/reject/{novelId}")
    public Result<Void> rejectNovel(@PathVariable Long novelId, @RequestParam String reason) {
        novelService.rejectNovel(novelId, reason);
        return Result.success();
    }
    
    @Operation(summary = "更新小说状态")
    @PutMapping("/status/{novelId}")
    public Result<Void> updateNovelStatus(@PathVariable Long novelId, @RequestParam Integer status) {
        novelService.updateNovelStatus(novelId, status);
        return Result.success();
    }
    
    @Operation(summary = "获取小说详情")
    @GetMapping("/detail/{novelId}")
    public Result<Novel> getNovelDetail(@PathVariable Long novelId) {
        Novel novel = novelService.getNovelDetail(novelId);
        return Result.success(novel);
    }
    
    @Operation(summary = "获取小说列表")
    @GetMapping("/list")
    public Result<PageResult<Novel>> getNovelList(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        PageResult<Novel> result = novelService.getNovelList(current, size, categoryId, keyword, status);
        return Result.success(result);
    }
    
    @Operation(summary = "获取分类列表")
    @GetMapping("/category")
    public Result<List<Category>> getCategoryList() {
        List<Category> categories = novelService.getCategoryList();
        return Result.success(categories);
    }
}
