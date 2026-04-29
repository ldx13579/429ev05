package com.novel.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.novel.common.PageResult;
import com.novel.dto.BookListDTO;
import com.novel.dto.BookListVO;
import com.novel.entity.BookList;
import com.novel.entity.BookListCollection;
import com.novel.entity.BookListItem;
import com.novel.entity.Novel;
import com.novel.entity.User;
import com.novel.exception.BusinessException;
import com.novel.mapper.BookListCollectionMapper;
import com.novel.mapper.BookListItemMapper;
import com.novel.mapper.BookListMapper;
import com.novel.mapper.NovelMapper;
import com.novel.mapper.UserMapper;
import com.novel.util.SecurityUtil;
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
public class BookListService {
    
    private final BookListMapper bookListMapper;
    private final BookListItemMapper bookListItemMapper;
    private final BookListCollectionMapper bookListCollectionMapper;
    private final UserMapper userMapper;
    private final NovelMapper novelMapper;
    
    @Transactional(rollbackFor = Exception.class)
    public Long createBookList(BookListDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        BookList bookList = new BookList();
        bookList.setUserId(userId);
        bookList.setName(dto.getName());
        bookList.setCover(dto.getCover());
        bookList.setDescription(dto.getDescription());
        bookList.setIsPublic(dto.getIsPublic() != null ? dto.getIsPublic() : 0);
        bookList.setNovelCount(0);
        bookList.setCollectCount(0L);
        bookList.setStatus(1);
        bookList.setDeleted(0);
        
        bookListMapper.insert(bookList);
        
        log.info("用户 {} 创建书单: {}", userId, bookList.getId());
        return bookList.getId();
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void updateBookList(BookListDTO dto) {
        Long userId = SecurityUtil.getCurrentUserId();
        BookList bookList = bookListMapper.selectById(dto.getId());
        
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        if (!bookList.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限修改此书单");
        }
        
        bookList.setName(dto.getName());
        bookList.setCover(dto.getCover());
        bookList.setDescription(dto.getDescription());
        if (dto.getIsPublic() != null) {
            bookList.setIsPublic(dto.getIsPublic());
        }
        
        bookListMapper.updateById(bookList);
        
        log.info("更新书单: {}", bookList.getId());
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void deleteBookList(Long bookListId) {
        Long userId = SecurityUtil.getCurrentUserId();
        BookList bookList = bookListMapper.selectById(bookListId);
        
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        if (!bookList.getUserId().equals(userId) && !SecurityUtil.isAdmin()) {
            throw new BusinessException("无权限删除此书单");
        }
        
        LambdaQueryWrapper<BookListItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(BookListItem::getBookListId, bookListId);
        bookListItemMapper.delete(itemWrapper);
        
        LambdaQueryWrapper<BookListCollection> collectionWrapper = new LambdaQueryWrapper<>();
        collectionWrapper.eq(BookListCollection::getBookListId, bookListId);
        bookListCollectionMapper.delete(collectionWrapper);
        
        bookListMapper.deleteById(bookListId);
        
        log.info("删除书单: {}", bookListId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void addNovelToBookList(Long bookListId, Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        BookList bookList = bookListMapper.selectById(bookListId);
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        if (!bookList.getUserId().equals(userId)) {
            throw new BusinessException("只能操作自己的书单");
        }
        
        Novel novel = novelMapper.selectById(novelId);
        if (novel == null) {
            throw new BusinessException("小说不存在");
        }
        
        LambdaQueryWrapper<BookListItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BookListItem::getBookListId, bookListId).eq(BookListItem::getNovelId, novelId);
        if (bookListItemMapper.exists(wrapper)) {
            throw new BusinessException("该小说已在此书单中");
        }
        
        LambdaQueryWrapper<BookListItem> sortWrapper = new LambdaQueryWrapper<>();
        sortWrapper.eq(BookListItem::getBookListId, bookListId)
                .orderByDesc(BookListItem::getSort)
                .last("LIMIT 1");
        BookListItem maxItem = bookListItemMapper.selectOne(sortWrapper);
        Integer maxSort = maxItem != null ? maxItem.getSort() : 0;
        
        BookListItem item = new BookListItem();
        item.setBookListId(bookListId);
        item.setNovelId(novelId);
        item.setSort(maxSort + 1);
        item.setDeleted(0);
        bookListItemMapper.insert(item);
        
        bookList.setNovelCount(bookList.getNovelCount() + 1);
        bookListMapper.updateById(bookList);
        
        log.info("添加小说 {} 到书单 {}", novelId, bookListId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void removeNovelFromBookList(Long bookListId, Long novelId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        BookList bookList = bookListMapper.selectById(bookListId);
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        if (!bookList.getUserId().equals(userId)) {
            throw new BusinessException("只能操作自己的书单");
        }
        
        LambdaQueryWrapper<BookListItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BookListItem::getBookListId, bookListId).eq(BookListItem::getNovelId, novelId);
        BookListItem item = bookListItemMapper.selectOne(wrapper);
        
        if (item == null) {
            throw new BusinessException("该小说不在此书单中");
        }
        
        bookListItemMapper.deleteById(item.getId());
        
        if (bookList.getNovelCount() > 0) {
            bookList.setNovelCount(bookList.getNovelCount() - 1);
            bookListMapper.updateById(bookList);
        }
        
        log.info("从书单 {} 移除小说 {}", bookListId, novelId);
    }
    
    @Transactional(rollbackFor = Exception.class)
    public void toggleCollect(Long bookListId) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        BookList bookList = bookListMapper.selectById(bookListId);
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        if (bookList.getIsPublic() != 1) {
            throw new BusinessException("只能收藏公开的书单");
        }
        
        LambdaQueryWrapper<BookListCollection> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BookListCollection::getUserId, userId).eq(BookListCollection::getBookListId, bookListId);
        BookListCollection existing = bookListCollectionMapper.selectOne(wrapper);
        
        if (existing == null) {
            BookListCollection collection = new BookListCollection();
            collection.setUserId(userId);
            collection.setBookListId(bookListId);
            collection.setDeleted(0);
            bookListCollectionMapper.insert(collection);
            
            bookList.setCollectCount(bookList.getCollectCount() + 1);
            bookListMapper.updateById(bookList);
            
            log.info("用户 {} 收藏书单 {}", userId, bookListId);
        } else {
            bookListCollectionMapper.deleteById(existing.getId());
            
            if (bookList.getCollectCount() > 0) {
                bookList.setCollectCount(bookList.getCollectCount() - 1);
                bookListMapper.updateById(bookList);
            }
            
            log.info("用户 {} 取消收藏书单 {}", userId, bookListId);
        }
    }
    
    public BookListVO getBookListDetail(Long bookListId) {
        BookList bookList = bookListMapper.selectById(bookListId);
        if (bookList == null) {
            throw new BusinessException("书单不存在");
        }
        
        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (bookList.getIsPublic() != 1 && 
            (currentUserId == null || !bookList.getUserId().equals(currentUserId) && !SecurityUtil.isAdmin())) {
            throw new BusinessException("书单不存在或无权限访问");
        }
        
        return convertToVO(bookList, true);
    }
    
    public PageResult<BookListVO> getUserBookLists(Integer page, Integer size) {
        Long userId = SecurityUtil.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        
        Page<BookList> bookListPage = new Page<>(page, size);
        
        LambdaQueryWrapper<BookList> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BookList::getUserId, userId)
                .eq(BookList::getStatus, 1)
                .orderByDesc(BookList::getCreateTime);
        
        bookListMapper.selectPage(bookListPage, wrapper);
        
        List<BookListVO> vos = bookListPage.getRecords().stream()
                .map(bl -> convertToVO(bl, false))
                .collect(Collectors.toList());
        
        return PageResult.of(vos, bookListPage.getTotal(), bookListPage.getCurrent(), bookListPage.getSize());
    }
    
    public PageResult<BookListVO> getPublicBookLists(Integer page, Integer size) {
        Page<BookList> bookListPage = new Page<>(page, size);
        
        LambdaQueryWrapper<BookList> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BookList::getIsPublic, 1)
                .eq(BookList::getStatus, 1)
                .orderByDesc(BookList::getCollectCount)
                .orderByDesc(BookList::getCreateTime);
        
        bookListMapper.selectPage(bookListPage, wrapper);
        
        List<BookListVO> vos = bookListPage.getRecords().stream()
                .map(bl -> convertToVO(bl, false))
                .collect(Collectors.toList());
        
        return PageResult.of(vos, bookListPage.getTotal(), bookListPage.getCurrent(), bookListPage.getSize());
    }
    
    private BookListVO convertToVO(BookList bookList, boolean includeNovels) {
        BookListVO vo = new BookListVO();
        BeanUtils.copyProperties(bookList, vo);
        
        User user = userMapper.selectById(bookList.getUserId());
        if (user != null) {
            vo.setUsername(user.getNickname() != null ? user.getNickname() : user.getUsername());
            vo.setAvatar(user.getAvatar());
        }
        
        Long currentUserId = SecurityUtil.getCurrentUserId();
        if (currentUserId != null) {
            LambdaQueryWrapper<BookListCollection> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BookListCollection::getUserId, currentUserId)
                    .eq(BookListCollection::getBookListId, bookList.getId());
            vo.setIsCollected(bookListCollectionMapper.exists(wrapper));
        }
        
        if (includeNovels) {
            LambdaQueryWrapper<BookListItem> itemWrapper = new LambdaQueryWrapper<>();
            itemWrapper.eq(BookListItem::getBookListId, bookList.getId())
                    .orderByAsc(BookListItem::getSort);
            
            List<BookListItem> items = bookListItemMapper.selectList(itemWrapper);
            List<Long> novelIds = items.stream()
                    .map(BookListItem::getNovelId)
                    .collect(Collectors.toList());
            
            if (CollUtil.isNotEmpty(novelIds)) {
                List<Novel> novels = novelMapper.selectBatchIds(novelIds);
                Map<Long, Novel> novelMap = novels.stream()
                        .collect(Collectors.toMap(Novel::getId, n -> n));
                
                List<Novel> sortedNovels = new ArrayList<>();
                for (BookListItem item : items) {
                    Novel novel = novelMap.get(item.getNovelId());
                    if (novel != null) {
                        sortedNovels.add(novel);
                    }
                }
                vo.setNovels(sortedNovels);
            }
        }
        
        return vo;
    }
}
