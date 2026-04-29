package com.novel.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.dto.RewardDTO;
import com.novel.dto.RewardVO;
import com.novel.entity.Chapter;
import com.novel.entity.Novel;
import com.novel.entity.Reward;
import com.novel.entity.User;
import com.novel.entity.UserWallet;
import com.novel.exception.BusinessException;
import com.novel.mapper.ChapterMapper;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.RewardMapper;
import com.novel.mapper.UserMapper;
import com.novel.mapper.UserWalletMapper;
import com.novel.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RewardService {
    
    private final RewardMapper rewardMapper;
    private final UserWalletMapper userWalletMapper;
    private final UserMapper userMapper;
    private final NovelMapper novelMapper;
    private final ChapterMapper chapterMapper;
    
    @Transactional(rollbackFor = Exception.class)
    public void reward(RewardDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        if (dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("打赏金额必须大于0");
        }
        
        Novel novel = novelMapper.selectById(dto.getNovelId());
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        Long authorId = novel.getAuthorId();
        if (authorId == null) {
            throw new BusinessException("小说作者信息缺失");
        }
        
        if (userId.equals(authorId)) {
            throw new BusinessException("不能打赏自己的作品");
        }
        
        LambdaQueryWrapper<UserWallet> payerWrapper = new LambdaQueryWrapper<>();
        payerWrapper.eq(UserWallet::getUserId, userId);
        UserWallet payerWallet = userWalletMapper.selectOne(payerWrapper);
        
        if (payerWallet == null || payerWallet.getBalance().compareTo(dto.getAmount()) < 0) {
            throw new BusinessException("余额不足");
        }
        
        payerWallet.setBalance(payerWallet.getBalance().subtract(dto.getAmount()));
        payerWallet.setTotalExpense(payerWallet.getTotalExpense().add(dto.getAmount()));
        userWalletMapper.updateById(payerWallet);
        
        LambdaQueryWrapper<UserWallet> payeeWrapper = new LambdaQueryWrapper<>();
        payeeWrapper.eq(UserWallet::getUserId, authorId);
        UserWallet payeeWallet = userWalletMapper.selectOne(payeeWrapper);
        
        if (payeeWallet == null) {
            payeeWallet = new UserWallet();
            payeeWallet.setUserId(authorId);
            payeeWallet.setBalance(dto.getAmount());
            payeeWallet.setTotalIncome(dto.getAmount());
            payeeWallet.setTotalExpense(BigDecimal.ZERO);
            payeeWallet.setDeleted(0);
            userWalletMapper.insert(payeeWallet);
        } else {
            payeeWallet.setBalance(payeeWallet.getBalance().add(dto.getAmount()));
            payeeWallet.setTotalIncome(payeeWallet.getTotalIncome().add(dto.getAmount()));
            userWalletMapper.updateById(payeeWallet);
        }
        
        Reward reward = new Reward();
        reward.setUserId(userId);
        reward.setToUserId(authorId);
        reward.setNovelId(dto.getNovelId());
        reward.setChapterId(dto.getChapterId());
        reward.setAmount(dto.getAmount());
        reward.setMessage(dto.getMessage());
        reward.setStatus(1);
        reward.setDeleted(0);
        rewardMapper.insert(reward);
        
        log.info("用户 {} 打赏作者 {} 金额: {}", userId, authorId, dto.getAmount());
    }
    
    public PageResult<RewardVO> getNovelRewards(Long novelId, Integer page, Integer size) {
        Page<Reward> rewardPage = new Page<>(page, size);
        
        LambdaQueryWrapper<Reward> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reward::getNovelId, novelId)
                .eq(Reward::getStatus, 1)
                .orderByDesc(Reward::getCreateTime);
        
        rewardMapper.selectPage(rewardPage, wrapper);
        
        List<RewardVO> vos = convertToVOList(rewardPage.getRecords());
        
        return PageResult.of(vos, rewardPage.getTotal(), rewardPage.getCurrent(), rewardPage.getSize());
    }
    
    public List<RewardVO> getFanRanking(Long novelId, Integer limit) {
        List<Reward> rewards = rewardMapper.selectList(
                new LambdaQueryWrapper<Reward>()
                        .eq(Reward::getNovelId, novelId)
                        .eq(Reward::getStatus, 1)
        );
        
        Map<Long, BigDecimal> userTotal = new HashMap<>();
        for (Reward reward : rewards) {
            userTotal.merge(reward.getUserId(), reward.getAmount(), BigDecimal::add);
        }
        
        List<Map.Entry<Long, BigDecimal>> sorted = userTotal.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(limit)
                .collect(Collectors.toList());
        
        List<Long> userIds = sorted.stream()
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        
        if (userIds.isEmpty()) {
            return List.of();
        }
        
        List<User> users = userMapper.selectBatchIds(userIds);
        Map<Long, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        
        Novel novel = novelMapper.selectById(novelId);
        String novelName = novel != null ? novel.getNovelName() : null;
        
        List<RewardVO> result = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : sorted) {
            User user = userMap.get(entry.getKey());
            if (user != null) {
                RewardVO vo = new RewardVO();
                vo.setUserId(user.getId());
                vo.setUsername(user.getNickname() != null ? user.getNickname() : user.getUsername());
                vo.setAvatar(user.getAvatar());
                vo.setNovelId(novelId);
                vo.setNovelName(novelName);
                vo.setAmount(entry.getValue());
                result.add(vo);
            }
        }
        
        return result;
    }
    
    private List<RewardVO> convertToVOList(List<Reward> rewards) {
        if (rewards == null || rewards.isEmpty()) {
            return List.of();
        }
        
        Set<Long> userIds = new HashSet<>();
        Set<Long> novelIds = new HashSet<>();
        Set<Long> chapterIds = new HashSet<>();
        
        for (Reward reward : rewards) {
            userIds.add(reward.getUserId());
            novelIds.add(reward.getNovelId());
            if (reward.getChapterId() != null) {
                chapterIds.add(reward.getChapterId());
            }
        }
        
        Map<Long, User> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(new ArrayList<>(userIds));
            userMap = users.stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }
        
        Map<Long, Novel> novelMap = new HashMap<>();
        if (!novelIds.isEmpty()) {
            List<Novel> novels = novelMapper.selectBatchIds(new ArrayList<>(novelIds));
            novelMap = novels.stream()
                    .collect(Collectors.toMap(Novel::getId, n -> n));
        }
        
        Map<Long, Chapter> chapterMap = new HashMap<>();
        if (!chapterIds.isEmpty()) {
            List<Chapter> chapters = chapterMapper.selectBatchIds(new ArrayList<>(chapterIds));
            chapterMap = chapters.stream()
                    .collect(Collectors.toMap(Chapter::getId, c -> c));
        }
        
        List<RewardVO> vos = new ArrayList<>();
        for (Reward reward : rewards) {
            RewardVO vo = new RewardVO();
            BeanUtils.copyProperties(reward, vo);
            
            User user = userMap.get(reward.getUserId());
            if (user != null) {
                vo.setUsername(user.getNickname() != null ? user.getNickname() : user.getUsername());
                vo.setAvatar(user.getAvatar());
            }
            
            Novel novel = novelMap.get(reward.getNovelId());
            if (novel != null) {
                vo.setNovelName(novel.getNovelName());
            }
            
            if (reward.getChapterId() != null) {
                Chapter chapter = chapterMap.get(reward.getChapterId());
                if (chapter != null) {
                    vo.setChapterName(chapter.getChapterName());
                }
            }
            
            vos.add(vo);
        }
        
        return vos;
    }
}
