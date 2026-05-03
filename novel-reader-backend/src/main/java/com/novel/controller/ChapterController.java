package com.novel.controller;

import com.novel.common.Result;
import com.novel.dto.ChapterDTO;
import com.novel.entity.Chapter;
import com.novel.service.ChapterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "章节管理", description = "章节相关接口")
@RestController
@RequestMapping("/chapter")
@RequiredArgsConstructor
public class ChapterController {
    
    private final ChapterService chapterService;
    
    @Operation(summary = "创建章节")
    @PostMapping
    public Result<Long> createChapter(@Valid @RequestBody ChapterDTO dto) {
        Long chapterId = chapterService.createChapter(dto);
        return Result.success(chapterId);
    }
    
    @Operation(summary = "更新章节")
    @PutMapping
    public Result<Void> updateChapter(@Valid @RequestBody ChapterDTO dto) {
        chapterService.updateChapter(dto);
        return Result.success();
    }
    
    @Operation(summary = "删除章节")
    @DeleteMapping("/{chapterId}")
    public Result<Void> deleteChapter(@PathVariable Long chapterId) {
        chapterService.deleteChapter(chapterId);
        return Result.success();
    }
    
    @Operation(summary = "发布章节")
    @PostMapping("/publish/{chapterId}")
    public Result<Void> publishChapter(@PathVariable Long chapterId) {
        chapterService.publishChapter(chapterId);
        return Result.success();
    }
    
    @Operation(summary = "获取章节详情")
    @GetMapping("/detail/{chapterId}")
    public Result<Chapter> getChapterDetail(@PathVariable Long chapterId) {
        Chapter chapter = chapterService.getChapterDetail(chapterId);
        return Result.success(chapter);
    }
    
    @Operation(summary = "按章节号获取章节")
    @GetMapping("/by-num/{novelId}/{chapterNum}")
    public Result<Chapter> getChapterByNum(@PathVariable Long novelId, @PathVariable Integer chapterNum) {
        Chapter chapter = chapterService.getChapterByNum(novelId, chapterNum);
        return Result.success(chapter);
    }
    
    @Operation(summary = "获取章节列表")
    @GetMapping("/list/{novelId}")
    public Result<List<Chapter>> getChapterList(
            @PathVariable Long novelId,
            @RequestParam(required = false) Integer status) {
        List<Chapter> chapters = chapterService.getChapterList(novelId, status);
        return Result.success(chapters);
    }
    
    @Operation(summary = "获取上一章")
    @GetMapping("/previous/{novelId}/{currentChapterNum}")
    public Result<Chapter> getPreviousChapter(
            @PathVariable Long novelId,
            @PathVariable Integer currentChapterNum) {
        Chapter chapter = chapterService.getPreviousChapter(novelId, currentChapterNum);
        return Result.success(chapter);
    }
    
    @Operation(summary = "获取下一章")
    @GetMapping("/next/{novelId}/{currentChapterNum}")
    public Result<Chapter> getNextChapter(
            @PathVariable Long novelId,
            @PathVariable Integer currentChapterNum) {
        Chapter chapter = chapterService.getNextChapter(novelId, currentChapterNum);
        return Result.success(chapter);
    }
    
    @Operation(summary = "批量导入TXT章节")
    @PostMapping("/import/{novelId}")
    public Result<Map<String, Object>> batchImportTxt(
            @PathVariable Long novelId,
            @RequestParam("file") MultipartFile file) throws IOException {
        List<Long> chapterIds = chapterService.batchImportTxt(novelId, file);
        Map<String, Object> result = new HashMap<>();
        result.put("chapterIds", chapterIds);
        result.put("count", chapterIds.size());
        return Result.success(result);
    }
}
