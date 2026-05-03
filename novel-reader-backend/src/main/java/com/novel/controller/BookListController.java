package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.dto.BookListDTO;
import com.novel.dto.BookListVO;
import com.novel.service.BookListService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "书单管理", description = "书单相关接口")
@RestController
@RequestMapping("/book-list")
@RequiredArgsConstructor
public class BookListController {
    
    private final BookListService bookListService;
    
    @Operation(summary = "创建书单")
    @PostMapping
    public Result<Long> createBookList(@Valid @RequestBody BookListDTO dto) {
        Long bookListId = bookListService.createBookList(dto);
        return Result.success(bookListId);
    }
    
    @Operation(summary = "更新书单")
    @PutMapping
    public Result<Void> updateBookList(@Valid @RequestBody BookListDTO dto) {
        bookListService.updateBookList(dto);
        return Result.success();
    }
    
    @Operation(summary = "删除书单")
    @DeleteMapping("/{bookListId}")
    public Result<Void> deleteBookList(@PathVariable Long bookListId) {
        bookListService.deleteBookList(bookListId);
        return Result.success();
    }
    
    @Operation(summary = "添加小说到书单")
    @PostMapping("/{bookListId}/novel/{novelId}")
    public Result<Void> addNovelToBookList(
            @PathVariable Long bookListId,
            @PathVariable Long novelId) {
        bookListService.addNovelToBookList(bookListId, novelId);
        return Result.success();
    }
    
    @Operation(summary = "从书单移除小说")
    @DeleteMapping("/{bookListId}/novel/{novelId}")
    public Result<Void> removeNovelFromBookList(
            @PathVariable Long bookListId,
            @PathVariable Long novelId) {
        bookListService.removeNovelFromBookList(bookListId, novelId);
        return Result.success();
    }
    
    @Operation(summary = "收藏/取消收藏书单")
    @PostMapping("/collect/{bookListId}")
    public Result<Void> toggleCollect(@PathVariable Long bookListId) {
        bookListService.toggleCollect(bookListId);
        return Result.success();
    }
    
    @Operation(summary = "获取书单详情")
    @GetMapping("/{bookListId}")
    public Result<BookListVO> getBookListDetail(@PathVariable Long bookListId) {
        BookListVO vo = bookListService.getBookListDetail(bookListId);
        return Result.success(vo);
    }
    
    @Operation(summary = "获取我的书单")
    @GetMapping("/my")
    public Result<PageResult<BookListVO>> getUserBookLists(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<BookListVO> result = bookListService.getUserBookLists(page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "获取公开书单")
    @GetMapping("/public")
    public Result<PageResult<BookListVO>> getPublicBookLists(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<BookListVO> result = bookListService.getPublicBookLists(page, size);
        return Result.success(result);
    }
}
