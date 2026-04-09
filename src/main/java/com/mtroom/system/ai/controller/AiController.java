package com.mtroom.system.ai.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.ai.dto.AiChatRequest;
import com.mtroom.system.ai.dto.AiChatResponse;
import com.mtroom.system.ai.dto.AiReservationConfirmRequest;
import com.mtroom.system.ai.dto.AiReservationRecommendRequest;
import com.mtroom.system.ai.dto.AiReservationRecommendResponse;
import com.mtroom.system.ai.entity.AiChat;
import com.mtroom.system.ai.service.AiReservationService;
import com.mtroom.system.ai.service.AiService;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai")
@PreAuthorize("hasAnyRole('USER','APPROVER','ADMIN')")
public class AiController {

    private final AiService aiService;
    private final AiReservationService aiReservationService;
    private final SysUserMapper sysUserMapper;

    public AiController(AiService aiService,
                        AiReservationService aiReservationService,
                        SysUserMapper sysUserMapper) {
        this.aiService = aiService;
        this.aiReservationService = aiReservationService;
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * 发送消息给 AI
     */
    @PostMapping("/chat")
    public ApiResponse<AiChatResponse> chat(Authentication authentication,
                                            @Valid @RequestBody AiChatRequest req) {
        String username = authentication.getName();
        Long userId = getUserIdByUsername(username);
        return ApiResponse.success(aiService.chat(userId, req));
    }

    /**
     * 获取对话历史
     */
    @GetMapping("/conversations/{conversationId}")
    public ApiResponse<java.util.List<AiChat>> getConversation(Authentication authentication,
                                                     @PathVariable String conversationId) {
        String username = authentication.getName();
        Long userId = getUserIdByUsername(username);
        return ApiResponse.success(aiService.getConversationHistory(userId, conversationId));
    }

    /**
     * 获取用户的所有对话
     */
    @GetMapping("/chats")
    public ApiResponse<Page<AiChat>> getUserChats(Authentication authentication,
                                                  @RequestParam(defaultValue = "1") Integer pageNum,
                                                  @RequestParam(defaultValue = "10") Integer pageSize) {
        String username = authentication.getName();
        Long userId = getUserIdByUsername(username);
        return ApiResponse.success(aiService.getUserChats(userId, pageNum, pageSize));
    }

    /**
     * 删除对话
     */
    @DeleteMapping("/conversations/{conversationId}")
    public ApiResponse<Void> deleteConversation(Authentication authentication,
                                               @PathVariable String conversationId) {
        String username = authentication.getName();
        Long userId = getUserIdByUsername(username);
        aiService.deleteConversation(userId, conversationId);
        return ApiResponse.success();
    }

    /**
     * 清空所有对话
     */
    @DeleteMapping("/chats/all")
    public ApiResponse<Void> clearAllChats(Authentication authentication) {
        String username = authentication.getName();
        Long userId = getUserIdByUsername(username);
        aiService.clearAllChats(userId);
        return ApiResponse.success();
    }

    @PostMapping("/reservation/recommend")
    @PreAuthorize("hasAuthority('reservation.create')")
    public ApiResponse<AiReservationRecommendResponse> recommendReservation(
            @Valid @RequestBody AiReservationRecommendRequest req) {
        return ApiResponse.success(aiReservationService.recommend(req));
    }

    @PostMapping("/reservation/confirm")
    @PreAuthorize("hasAuthority('reservation.create')")
    public ApiResponse<java.util.Map<String, Long>> confirmReservation(Authentication authentication,
                                                                       @Valid @RequestBody AiReservationConfirmRequest req) {
        Long id = aiReservationService.confirm(authentication.getName(), req);
        return ApiResponse.success(java.util.Map.of("id", id));
    }

    /**
     * 根据用户名获取用户ID
     */
    private Long getUserIdByUsername(String username) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return user.getId();
    }
}
