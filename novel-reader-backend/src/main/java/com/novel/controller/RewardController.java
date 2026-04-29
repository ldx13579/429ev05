package com.novel.controller;

import com.novel.common.PageResult;
import com.novel.common.Result;
import com.novel.dto.RewardDTO;
import com.novel.dto.RewardVO;
import com.novel.service.RewardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "打赏管理", description = "打赏相关接口")
@RestController
@RequestMapping("/reward")
@RequiredArgsConstructor
public class RewardController {
    
    private final RewardService rewardService;
    
    @Operation(summary = "打赏作者")
    @PostMapping
    public Result<Void> reward(@Valid @RequestBody RewardDTO dto) {
        rewardService.reward(dto);
        return Result.success();
    }
    
    @Operation(summary = "获取小说打赏记录")
    @GetMapping("/novel/{novelId}")
    public Result<PageResult<RewardVO>> getNovelRewards(
            @PathVariable Long novelId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<RewardVO> result = rewardService.getNovelRewards(novelId, page, size);
        return Result.success(result);
    }
    
    @Operation(summary = "获取粉丝排行榜")
    @GetMapping("/fans/{novelId}")
    public Result<List<RewardVO>> getFanRanking(
            @PathVariable Long novelId,
            @RequestParam(defaultValue = "10") Integer limit) {
        List<RewardVO> result = rewardService.getFanRanking(novelId, limit);
        return Result.success(result);
    }
}
