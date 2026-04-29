package com.novel.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.dto.CommentDTO;
import com.novel.dto.CommentVO;
import com.novel.entity.Comment;
import com.novel.entity.CommentLike;
import com.novel.entity.User;
import com.novel.exception.BusinessException;
import com.novel.mapper.CommentLikeMapper;
import com.novel.mapper.CommentMapper;
import com.novel.mapper.UserMapper;
import com.novel.util.SecurityUtil;
import com.novel.util.SensitiveWordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService {
    
    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final UserMapper userMapper;
    private final SensitiveWordUtil sensitiveWordUtil;
    
    @Transactional(rollbackFor = Exception.class)
    public Long createComment(CommentDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        String filteredContent = sensitiveWordUtil.filterSensitiveWord(dto.getContent());
        
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setNovelId(dto.getNovelId());
        comment.setChapterId(dto.getChapterId());
        comment.setParentId(dto.getParentId());
        comment.setReplyToUserId(dto.getReplyToUserId());
        comment.setContent(filteredContent);
        comment.setLikeCount(0);
        comment.setReplyCount(0);
        comment.setStatus(1);
        comment.setType(dto.getType() != null ? dto.getType() : 0);
        comment.setDeleted(0);
        
        if (dto.getParentId() != null && dto.getParentId() > 0) {
            Comment parent = commentMapper.selectById(dto.getParentId());
            if (parent != null) {
                parent.setReplyCount(parent.getReplyCount() + 1);
                commentMapper.updateById(parent);
            }
        }
        
        commentMapper.insert(comment);
        
        log.info("用户 {} 发表评论: {}", userId, comment.getId());
        return comment.getId();
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId) {
        Long userId = SecurityUtil.getCurrentUserId();
        Comment comment = commentMapper.selectById(commentId);
        
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        
        if (!comment.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限删除此评论");
        }
        
        if (comment.getParentId() != null && comment.getParentId() > 0) {
            Comment parent = commentMapper.selectById(comment.getParentId());
            if (parent != null && parent.getReplyCount() > 0) {
                parent.setReplyCount(parent.getReplyCount() - 1);
                commentMapper.updateById(parent);
            }
        }
        
        commentMapper.deleteById(commentId);
        
        log.info("删除评论: {}", commentId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void toggleLike(Long commentId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在");
        }
        
        LambdaQueryWrapper<CommentLike> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CommentLike::getUserId, userId).eq(CommentLike::getCommentId, commentId);
        CommentLike existing = commentLikeMapper.selectOne(wrapper);
        
        if (existing == null) {
            CommentLike like = new CommentLike();
            like.setUserId(userId);
            like.setCommentId(commentId);
            like.setDeleted(0);
            commentLikeMapper.insert(like);
            
            comment.setLikeCount(comment.getLikeCount() + 1);
            commentMapper.updateById(comment);
            
            log.info("用户 {} 点赞评论: {}", userId, commentId);
        } else {
            commentLikeMapper.deleteById(existing.getId());
            
            if (comment.getLikeCount() > 0) {
                comment.setLikeCount(comment.getLikeCount() - 1);
                commentMapper.updateById(comment);
            }
            
            log.info("用户 {} 取消点赞评论: {}", userId, commentId);
        }
    }
    
    public PageResult<CommentVO> getNovelComments(Long novelId, Integer page, Integer size) {
        Page<Comment> commentPage = new Page<>(page, size);
        
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getNovelId, novelId)
                .isNull(Comment::getParentId)
                .eq(Comment::getStatus, 1)
                .orderByDesc(Comment::getCreateTime);
        
        commentMapper.selectPage(commentPage, wrapper);
        
        List<CommentVO> vos = convertToVOList(commentPage.getRecords());
        
        return PageResult.of(vos, commentPage.getTotal(), commentPage.getCurrent(), commentPage.getSize());
    }
    
    public PageResult<CommentVO> getChapterComments(Long chapterId, Integer page, Integer size) {
        Page<Comment> commentPage = new Page<>(page, size);
        
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getChapterId, chapterId)
                .isNull(Comment::getParentId)
                .eq(Comment::getStatus, 1)
                .orderByDesc(Comment::getCreateTime);
        
        commentMapper.selectPage(commentPage, wrapper);
        
        List<CommentVO> vos = convertToVOList(commentPage.getRecords());
        
        return PageResult.of(vos, commentPage.getTotal(), commentPage.getCurrent(), commentPage.getSize());
    }
    
    public List<CommentVO> getReplies(Long parentId) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getParentId, parentId)
                .eq(Comment::getStatus, 1)
                .orderByAsc(Comment::getCreateTime);
        
        List<Comment> comments = commentMapper.selectList(wrapper);
        return convertToVOList(comments);
    }
    
    private List<CommentVO> convertToVOList(List<Comment> comments) {
        if (CollUtil.isEmpty(comments)) {
            return List.of();
        }
        
        Long currentUserId = SecurityUtil.getCurrentUserId();
        
        Set<Long> userIds = new HashSet<>();
        for (Comment comment : comments) {
            userIds.add(comment.getUserId());
            if (comment.getReplyToUserId() != null) {
                userIds.add(comment.getReplyToUserId());
            }
        }
        
        List<User> users = userMapper.selectBatchIds(new ArrayList<>(userIds));
        Map<Long, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        
        Set<Long> commentIds = comments.stream()
                .map(Comment::getId)
                .collect(Collectors.toSet());
        
        Set<Long> likedCommentIds = new HashSet<>();
        if (currentUserId != null) {
            LambdaQueryWrapper<CommentLike> likeWrapper = new LambdaQueryWrapper<>();
            likeWrapper.eq(CommentLike::getUserId, currentUserId)
                    .in(CommentLike::getCommentId, commentIds);
            List<CommentLike> likes = commentLikeMapper.selectList(likeWrapper);
            likedCommentIds = likes.stream()
                    .map(CommentLike::getCommentId)
                    .collect(Collectors.toSet());
        }
        
        List<CommentVO> vos = new ArrayList<>();
        for (Comment comment : comments) {
            CommentVO vo = new CommentVO();
            BeanUtils.copyProperties(comment, vo);
            
            User user = userMap.get(comment.getUserId());
            if (user != null) {
                vo.setUsername(user.getNickname() != null ? user.getNickname() : user.getUsername());
                vo.setAvatar(user.getAvatar());
            }
            
            if (comment.getReplyToUserId() != null) {
                User replyToUser = userMap.get(comment.getReplyToUserId());
                if (replyToUser != null) {
                    vo.setReplyToUsername(replyToUser.getNickname() != null ? 
                            replyToUser.getNickname() : replyToUser.getUsername());
                }
            }
            
            vo.setIsLiked(likedCommentIds.contains(comment.getId()));
            vos.add(vo);
        }
        
        return vos;
    }
}
