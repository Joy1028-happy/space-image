package com.spaceimage.backend.controller;

import com.spaceimage.backend.common.BaseResponse;
import com.spaceimage.backend.common.DeleteRequest;
import com.spaceimage.backend.common.ResultUtils;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserAddRequest;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserEditRequest;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.spaceimage.backend.model.entity.SpaceUser;
import com.spaceimage.backend.model.vo.SpaceUserVO;
import com.spaceimage.backend.service.SpaceUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 空间成员管理
 */
@RestController
@RequestMapping("/spaceUser")
@Slf4j
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;

    /**
     * 添加成员到空间
     */
    @PostMapping("/add")
    public BaseResponse<Long> addSpaceUser(@RequestBody SpaceUserAddRequest spaceUserAddRequest) {
        return ResultUtils.success(spaceUserService.addManagedSpaceUser(spaceUserAddRequest));
    }

    /**
     * 从空间移除成员
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteSpaceUser(@RequestBody DeleteRequest deleteRequest) {
        return ResultUtils.success(spaceUserService.deleteSpaceUser(deleteRequest));
    }

    /**
     * 查询某个成员在某个空间的信息
     */
    @PostMapping("/get")
    public BaseResponse<SpaceUser> getSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest) {
        return ResultUtils.success(spaceUserService.getSpaceUser(spaceUserQueryRequest));
    }

    /**
     * 查询成员信息列表
     */
    @PostMapping("/list")
    public BaseResponse<List<SpaceUserVO>> listSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest) {
        return ResultUtils.success(spaceUserService.listSpaceUser(spaceUserQueryRequest));
    }

    /**
     * 编辑成员信息（设置权限）
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editSpaceUser(@RequestBody SpaceUserEditRequest spaceUserEditRequest) {
        return ResultUtils.success(spaceUserService.editSpaceUser(spaceUserEditRequest));
    }

    /**
     * 查询我加入的团队空间列表
     */
    @PostMapping("/list/my")
    public BaseResponse<List<SpaceUserVO>> listMyTeamSpace() {
        return ResultUtils.success(spaceUserService.listMyTeamSpace());
    }
}
