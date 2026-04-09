package com.mtroom.system.forum.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.forum.dto.ForumCommentCreateRequest;
import com.mtroom.system.forum.dto.ForumPostCreateRequest;
import com.mtroom.system.forum.entity.ForumPost;
import com.mtroom.system.forum.service.ForumService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/forum")
public class ForumController {

    private final ForumService forumService;

    public ForumController(ForumService forumService) {
        this.forumService = forumService;
    }

    @GetMapping("/posts")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Page<ForumPost>> pagePosts(Authentication authentication,
                                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                                  @RequestParam(required = false) String keyword) {
        return ApiResponse.success(forumService.pagePosts(authentication.getName(), pageNum, pageSize, keyword));
    }

    @PostMapping("/posts")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Map<String, Long>> createPost(Authentication authentication,
                                                     @Valid @RequestBody ForumPostCreateRequest req) {
        return ApiResponse.success(Map.of("id", forumService.createPost(authentication.getName(), req)));
    }

    @GetMapping("/posts/{id}")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Map<String, Object>> detail(Authentication authentication,
                                                   @PathVariable Long id) {
        return ApiResponse.success(forumService.detail(authentication.getName(), id));
    }

    @PostMapping("/posts/{id}/comments")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Map<String, Long>> addComment(Authentication authentication,
                                                     @PathVariable Long id,
                                                     @Valid @RequestBody ForumCommentCreateRequest req) {
        return ApiResponse.success(Map.of("id", forumService.addComment(authentication.getName(), id, req)));
    }

    @PostMapping("/posts/{id}/like")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Map<String, Object>> toggleLike(Authentication authentication,
                                                       @PathVariable Long id) {
        return ApiResponse.success(forumService.toggleLike(authentication.getName(), id));
    }

    @PostMapping("/posts/{id}/favorite")
    @PreAuthorize("hasAuthority('forum.use')")
    public ApiResponse<Map<String, Object>> toggleFavorite(Authentication authentication,
                                                           @PathVariable Long id) {
        return ApiResponse.success(forumService.toggleFavorite(authentication.getName(), id));
    }

    @DeleteMapping("/admin/posts/{id}")
    @PreAuthorize("hasAuthority('forum.manage')")
    public ApiResponse<Void> deletePost(@PathVariable Long id) {
        forumService.deletePost(id);
        return ApiResponse.success();
    }

    @PatchMapping("/admin/posts/{id}/top")
    @PreAuthorize("hasAuthority('forum.manage')")
    public ApiResponse<Void> setTop(@PathVariable Long id,
                                    @RequestParam Boolean top) {
        forumService.setTop(id, top);
        return ApiResponse.success();
    }

    @DeleteMapping("/admin/comments/{id}")
    @PreAuthorize("hasAuthority('forum.manage')")
    public ApiResponse<Void> deleteComment(@PathVariable Long id) {
        forumService.deleteComment(id);
        return ApiResponse.success();
    }
}
