package com.mtroom.system.forum.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.forum.dto.ForumCommentCreateRequest;
import com.mtroom.system.forum.dto.ForumPostCreateRequest;
import com.mtroom.system.forum.entity.ForumComment;
import com.mtroom.system.forum.entity.ForumPostFavorite;
import com.mtroom.system.forum.entity.ForumPostLike;
import com.mtroom.system.forum.entity.ForumPost;
import com.mtroom.system.forum.mapper.ForumCommentMapper;
import com.mtroom.system.forum.mapper.ForumPostFavoriteMapper;
import com.mtroom.system.forum.mapper.ForumPostLikeMapper;
import com.mtroom.system.forum.mapper.ForumPostMapper;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForumService {

    private final ForumPostMapper forumPostMapper;
    private final ForumCommentMapper forumCommentMapper;
    private final ForumPostLikeMapper forumPostLikeMapper;
    private final ForumPostFavoriteMapper forumPostFavoriteMapper;
    private final SysUserMapper sysUserMapper;
    private final NotificationMapper notificationMapper;

    public ForumService(ForumPostMapper forumPostMapper,
                        ForumCommentMapper forumCommentMapper,
                        ForumPostLikeMapper forumPostLikeMapper,
                        ForumPostFavoriteMapper forumPostFavoriteMapper,
                        SysUserMapper sysUserMapper,
                        NotificationMapper notificationMapper) {
        this.forumPostMapper = forumPostMapper;
        this.forumCommentMapper = forumCommentMapper;
        this.forumPostLikeMapper = forumPostLikeMapper;
        this.forumPostFavoriteMapper = forumPostFavoriteMapper;
        this.sysUserMapper = sysUserMapper;
        this.notificationMapper = notificationMapper;
    }

    public Page<ForumPost> pagePosts(String username, Integer pageNum, Integer pageSize, String keyword) {
        SysUser currentUser = getUser(username);
        LambdaQueryWrapper<ForumPost> qw = new LambdaQueryWrapper<ForumPost>()
                .eq(ForumPost::getIsDeleted, 0)
            .orderByDesc(ForumPost::getIsTop)
                .orderByDesc(ForumPost::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(ForumPost::getTitle, keyword)
                    .or().like(ForumPost::getContent, keyword)
                    .or().like(ForumPost::getAuthorName, keyword));
        }
        Page<ForumPost> page = forumPostMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        for (ForumPost post : page.getRecords()) {
            enrichPost(post, currentUser.getId());
        }
        return page;
    }

    @Transactional
    public Long createPost(String username, ForumPostCreateRequest req) {
        SysUser user = getUser(username);
        ForumPost post = new ForumPost();
        post.setUserId(user.getId());
        post.setAuthorName(user.getRealName());
        post.setTitle(req.getTitle().trim());
        post.setContent(req.getContent().trim());
        post.setIsTop(0);
        post.setViewCount(0);
        post.setIsDeleted(0);
        forumPostMapper.insert(post);
        return post.getId();
    }

    @Transactional
    public Map<String, Object> detail(String username, Long postId) {
        SysUser currentUser = getUser(username);
        ForumPost post = getEnabledPost(postId);
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        forumPostMapper.updateById(post);
        enrichPost(post, currentUser.getId());

        List<ForumComment> comments = forumCommentMapper.selectList(new LambdaQueryWrapper<ForumComment>()
                .eq(ForumComment::getPostId, postId)
                .eq(ForumComment::getIsDeleted, 0)
                .orderByAsc(ForumComment::getCreatedAt));

        Map<String, Object> result = new HashMap<>();
        result.put("post", post);
        result.put("comments", comments);
        result.put("commentCount", comments.size());
        return result;
    }

    @Transactional
    public Long addComment(String username, Long postId, ForumCommentCreateRequest req) {
        SysUser user = getUser(username);
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "帖子不存在");
        }

        ForumComment parentComment = null;
        if (req.getParentCommentId() != null) {
            parentComment = forumCommentMapper.selectById(req.getParentCommentId());
            if (parentComment == null
                    || Integer.valueOf(1).equals(parentComment.getIsDeleted())
                    || !postId.equals(parentComment.getPostId())) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "回复的评论不存在");
            }
        }

        ForumComment comment = new ForumComment();
        comment.setPostId(postId);
        comment.setParentCommentId(parentComment == null ? null : parentComment.getId());
        comment.setUserId(user.getId());
        comment.setReplyToUserId(parentComment == null ? null : parentComment.getUserId());
        comment.setReplyToAuthorName(parentComment == null ? null : parentComment.getAuthorName());
        comment.setAuthorName(user.getRealName());
        comment.setContent(req.getContent().trim());
        comment.setIsDeleted(0);
        forumCommentMapper.insert(comment);

        notifyByComment(post, user, comment, parentComment);
        return comment.getId();
    }

    @Transactional
    public Map<String, Object> toggleLike(String username, Long postId) {
        SysUser currentUser = getUser(username);
        ForumPost post = getEnabledPost(postId);
        ForumPostLike like = forumPostLikeMapper.selectOne(new LambdaQueryWrapper<ForumPostLike>()
                .eq(ForumPostLike::getPostId, postId)
                .eq(ForumPostLike::getUserId, currentUser.getId())
                .last("LIMIT 1"));
        boolean liked;
        if (like == null) {
            ForumPostLike newLike = new ForumPostLike();
            newLike.setPostId(postId);
            newLike.setUserId(currentUser.getId());
            forumPostLikeMapper.insert(newLike);
            liked = true;
        } else {
            forumPostLikeMapper.deleteById(like.getId());
            liked = false;
        }
        return buildInteractionResult(post, currentUser.getId(), liked, null);
    }

    @Transactional
    public Map<String, Object> toggleFavorite(String username, Long postId) {
        SysUser currentUser = getUser(username);
        ForumPost post = getEnabledPost(postId);
        ForumPostFavorite favorite = forumPostFavoriteMapper.selectOne(new LambdaQueryWrapper<ForumPostFavorite>()
                .eq(ForumPostFavorite::getPostId, postId)
                .eq(ForumPostFavorite::getUserId, currentUser.getId())
                .last("LIMIT 1"));
        boolean favorited;
        if (favorite == null) {
            ForumPostFavorite newFavorite = new ForumPostFavorite();
            newFavorite.setPostId(postId);
            newFavorite.setUserId(currentUser.getId());
            forumPostFavoriteMapper.insert(newFavorite);
            favorited = true;
        } else {
            forumPostFavoriteMapper.deleteById(favorite.getId());
            favorited = false;
        }
        return buildInteractionResult(post, currentUser.getId(), null, favorited);
    }

    @Transactional
    public void deletePost(Long postId) {
        ForumPost post = getEnabledPost(postId);
        post.setIsDeleted(1);
        forumPostMapper.updateById(post);
    }

    @Transactional
    public void setTop(Long postId, Boolean top) {
        ForumPost post = getEnabledPost(postId);
        post.setIsTop(Boolean.TRUE.equals(top) ? 1 : 0);
        forumPostMapper.updateById(post);
    }

    @Transactional
    public void deleteComment(Long commentId) {
        ForumComment comment = forumCommentMapper.selectById(commentId);
        if (comment == null || Integer.valueOf(1).equals(comment.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "评论不存在");
        }
        comment.setIsDeleted(1);
        forumCommentMapper.updateById(comment);
    }

        private ForumPost getEnabledPost(Long postId) {
        ForumPost post = forumPostMapper.selectById(postId);
        if (post == null || Integer.valueOf(1).equals(post.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "帖子不存在");
        }
        return post;
        }

        private void enrichPost(ForumPost post, Long currentUserId) {
        Integer commentCount = Math.toIntExact(forumCommentMapper.selectCount(new LambdaQueryWrapper<ForumComment>()
            .eq(ForumComment::getPostId, post.getId())
            .eq(ForumComment::getIsDeleted, 0)));
        Integer likeCount = Math.toIntExact(forumPostLikeMapper.selectCount(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getPostId, post.getId())));
        Integer favoriteCount = Math.toIntExact(forumPostFavoriteMapper.selectCount(new LambdaQueryWrapper<ForumPostFavorite>()
            .eq(ForumPostFavorite::getPostId, post.getId())));
        boolean liked = forumPostLikeMapper.selectCount(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getPostId, post.getId())
            .eq(ForumPostLike::getUserId, currentUserId)) > 0;
        boolean favorited = forumPostFavoriteMapper.selectCount(new LambdaQueryWrapper<ForumPostFavorite>()
            .eq(ForumPostFavorite::getPostId, post.getId())
            .eq(ForumPostFavorite::getUserId, currentUserId)) > 0;
        post.setViewCount(post.getViewCount() == null ? 0 : post.getViewCount());
        post.setCommentCount(commentCount);
        post.setLikeCount(likeCount);
        post.setFavoriteCount(favoriteCount);
        post.setLiked(liked);
        post.setFavorited(favorited);
        }

        private Map<String, Object> buildInteractionResult(ForumPost post, Long currentUserId, Boolean liked, Boolean favorited) {
        int likeCount = Math.toIntExact(forumPostLikeMapper.selectCount(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getPostId, post.getId())));
        int favoriteCount = Math.toIntExact(forumPostFavoriteMapper.selectCount(new LambdaQueryWrapper<ForumPostFavorite>()
            .eq(ForumPostFavorite::getPostId, post.getId())));
        boolean currentLiked = liked != null
            ? liked
            : forumPostLikeMapper.selectCount(new LambdaQueryWrapper<ForumPostLike>()
            .eq(ForumPostLike::getPostId, post.getId())
            .eq(ForumPostLike::getUserId, currentUserId)) > 0;
        boolean currentFavorited = favorited != null
            ? favorited
            : forumPostFavoriteMapper.selectCount(new LambdaQueryWrapper<ForumPostFavorite>()
            .eq(ForumPostFavorite::getPostId, post.getId())
            .eq(ForumPostFavorite::getUserId, currentUserId)) > 0;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("postId", post.getId());
        result.put("likeCount", likeCount);
        result.put("favoriteCount", favoriteCount);
        result.put("liked", currentLiked);
        result.put("favorited", currentFavorited);
        return result;
        }

    private SysUser getUser(String username) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return user;
    }

    private void notifyByComment(ForumPost post, SysUser currentUser, ForumComment currentComment, ForumComment parentComment) {
        if (!post.getUserId().equals(currentUser.getId())) {
            Notification notification = new Notification();
            notification.setUserId(post.getUserId());
            notification.setNoticeType("SYSTEM");
            notification.setTitle("帖子收到新评论");
            notification.setContent("您的帖子《" + post.getTitle() + "》有新评论：" + currentComment.getContent());
            notification.setIsRead(0);
            notificationMapper.insert(notification);
        }

        if (parentComment != null
                && parentComment.getUserId() != null
                && !parentComment.getUserId().equals(currentUser.getId())
                && !parentComment.getUserId().equals(post.getUserId())) {
            Notification notification = new Notification();
            notification.setUserId(parentComment.getUserId());
            notification.setNoticeType("SYSTEM");
            notification.setTitle("评论收到新回复");
            notification.setContent("您在帖子《" + post.getTitle() + "》下的评论收到回复：" + currentComment.getContent());
            notification.setIsRead(0);
            notificationMapper.insert(notification);
        }
    }
}
