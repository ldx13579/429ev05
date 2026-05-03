package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.entity.Novel;
import com.novel.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "搜索管理", description = "搜索相关接口")
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class SearchController {
    
    private final SearchService searchService;
    
    @Operation(summary = "搜索小说")
    @GetMapping
    public Result<PageResult<Novel>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, defaultValue = "click") String sortBy,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Novel> result = searchService.search(keyword, categoryId, sortBy, page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "拼音搜索")
    @GetMapping("/pinyin")
    public Result<PageResult<Novel>> searchByPinyin(
            @RequestParam String pinyin,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<Novel> result = searchService.searchByPinyin(pinyin, categoryId, page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "搜索建议")
    @GetMapping("/suggestions")
    public Result<List<String>> getSuggestions(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<String> suggestions = searchService.getSuggestions(keyword, limit);
        return Result.success(suggestions);
    }
}
