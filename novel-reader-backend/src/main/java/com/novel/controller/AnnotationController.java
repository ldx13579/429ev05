package com.novel.controller;

import com.novel.common.Result;
import com.novel.entity.Annotation;
import com.novel.service.AnnotationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "批注管理", description = "阅读批注相关接口")
@RestController
@RequestMapping("/annotation")
@RequiredArgsConstructor
public class AnnotationController {
    
    private final AnnotationService annotationService;
    
    @Operation(summary = "创建批注")
    @PostMapping
    public Result<Long> createAnnotation(@RequestBody Annotation annotation) {
        Long annotationId = annotationService.createAnnotation(annotation);
        return Result.success(annotationId);
    }
    
    @Operation(summary = "更新批注")
    @PutMapping
    public Result<Void> updateAnnotation(@RequestBody Annotation annotation) {
        annotationService.updateAnnotation(annotation);
        return Result.success();
    }
    
    @Operation(summary = "删除批注")
    @DeleteMapping("/{annotationId}")
    public Result<Void> deleteAnnotation(@PathVariable Long annotationId) {
        annotationService.deleteAnnotation(annotationId);
        return Result.success();
    }
    
    @Operation(summary = "获取章节批注")
    @GetMapping("/chapter/{novelId}/{chapterId}")
    public Result<List<Annotation>> getChapterAnnotations(
            @PathVariable Long novelId,
            @PathVariable Long chapterId) {
        List<Annotation> annotations = annotationService.getChapterAnnotations(novelId, chapterId);
        return Result.success(annotations);
    }
    
    @Operation(summary = "获取小说所有批注")
    @GetMapping("/novel/{novelId}")
    public Result<List<Annotation>> getNovelAnnotations(@PathVariable Long novelId) {
        List<Annotation> annotations = annotationService.getNovelAnnotations(novelId);
        return Result.success(annotations);
    }
}
