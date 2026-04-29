package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.dto.CommentDTO;
import com.novel.dto.CommentVO;
import com.novel.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "评论管理", description = "评论相关接口")
@RestController
@RequestMapping("/comment")
@RequiredArgsConstructor
public class CommentController {
    
    private final CommentService commentService;
    
    @Operation(summary = "发表评论")
    @PostMapping
    public Result<Long> createComment(@Valid @RequestBody CommentDTO dto) {
        Long commentId = commentService.createComment(dto);
        return Result.success(commentId);
    }
    
    @Operation(summary = "删除评论")
    @DeleteMapping("/{commentId}")
    public Result<Void> deleteComment(@PathVariable Long commentId) {
        commentService.deleteComment(commentId);
        return Result.success();
    }
    
    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/like/{commentId}")
    public Result<Void> toggleLike(@PathVariable Long commentId) {
        commentService.toggleLike(commentId);
        return Result.success();
    }
    
    @Operation(summary = "获取小说评论列表")
    @GetMapping("/novel/{novelId}")
    public Result<PageResult<CommentVO>> getNovelComments(
            @PathVariable Long novelId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<CommentVO> result = commentService.getNovelComments(novelId, page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "获取章节评论列表")
    @GetMapping("/chapter/{chapterId}")
    public Result<PageResult<CommentVO>> getChapterComments(
            @PathVariable Long chapterId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<CommentVO> result = commentService.getChapterComments(chapterId, page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "获取评论回复列表")
    @GetMapping("/replies/{parentId}")
    public Result<List<CommentVO>> getReplies(@PathVariable Long parentId) {
        List<CommentVO> replies = commentService.getReplies(parentId);
        return Result.success(replies);
    }
}
