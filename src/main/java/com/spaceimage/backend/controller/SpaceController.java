package com.spaceimage.backend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.spaceimage.backend.annotation.AuthCheck;
import com.spaceimage.backend.common.BaseResponse;
import com.spaceimage.backend.common.DeleteRequest;
import com.spaceimage.backend.common.ResultUtils;
import com.spaceimage.backend.constant.UserConstant;
import com.spaceimage.backend.exception.ErrorCode;
import com.spaceimage.backend.exception.ThrowUtils;
import com.spaceimage.backend.model.dto.space.*;
import com.spaceimage.backend.model.entity.Space;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.vo.SpaceVO;
import com.spaceimage.backend.service.SpaceService;
import com.spaceimage.backend.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 */
@Slf4j
@RestController
@RequestMapping("/space")
public class SpaceController {

    @Resource
    private UserService userService;

    @Resource
    private SpaceService spaceService;


    @PostMapping("/add")
    public BaseResponse<Long> addSpace(@RequestBody SpaceAddRequest spaceAddRequest) {
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser();
        long newId = spaceService.addSpace(spaceAddRequest, loginUser);
        return ResultUtils.success(newId);
    }

    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteSpace(@RequestBody DeleteRequest deleteRequest) {
        return ResultUtils.success(spaceService.deleteSpace(deleteRequest));
    }

    /**
     * 更新空间（仅管理员可用）
     *
     * @param spaceUpdateRequest
     * @return
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateSpace(@RequestBody SpaceUpdateRequest spaceUpdateRequest) {
        return ResultUtils.success(spaceService.updateSpace(spaceUpdateRequest));
    }

    /**
     * 根据 id 获取空间（仅管理员可用）
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Space> getSpaceById(long id) {
        return ResultUtils.success(spaceService.getSpaceById(id));
    }

    /**
     * 根据 id 获取空间（封装类）
     */
    @GetMapping("/get/vo")
    public BaseResponse<SpaceVO> getSpaceVOById(long id) {
        return ResultUtils.success(spaceService.getSpaceVOById(id));
    }

    /**
     * 分页获取空间列表（仅管理员可用）
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Space>> listSpaceByPage(@RequestBody SpaceQueryRequest spaceQueryRequest) {
        return ResultUtils.success(spaceService.listSpaceByPage(spaceQueryRequest));
    }

    /**
     * 分页获取空间列表（封装类）
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<SpaceVO>> listSpaceVOByPage(@RequestBody SpaceQueryRequest spaceQueryRequest) {
        return ResultUtils.success(spaceService.listSpaceVOByPage(spaceQueryRequest));
    }

    /**
     * 编辑空间（给用户使用）
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editSpace(@RequestBody SpaceEditRequest spaceEditRequest) {
        return ResultUtils.success(spaceService.editSpace(spaceEditRequest));
    }

    /**
     * 获取空间级别列表，便于前端展示
     *
     * @return
     */
    @GetMapping("/list/level")
    public BaseResponse<List<SpaceLevel>> listSpaceLevel() {
        return ResultUtils.success(spaceService.listSpaceLevel());
    }
}
