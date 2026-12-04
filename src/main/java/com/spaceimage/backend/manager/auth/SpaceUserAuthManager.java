package com.spaceimage.backend.manager.auth;

import com.spaceimage.backend.model.entity.Picture;
import com.spaceimage.backend.service.SpaceService;
import com.spaceimage.backend.exception.ErrorCode;
import com.spaceimage.backend.exception.ThrowUtils;
import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.spaceimage.backend.manager.auth.model.SpaceUserAuthConfig;
import com.spaceimage.backend.manager.auth.model.SpaceUserPermissionConstant;
import com.spaceimage.backend.manager.auth.model.SpaceUserRole;
import com.spaceimage.backend.model.entity.Space;
import com.spaceimage.backend.model.entity.SpaceUser;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.enums.SpaceRoleEnum;
import com.spaceimage.backend.model.enums.SpaceTypeEnum;
import com.spaceimage.backend.service.SpaceUserService;
import com.spaceimage.backend.service.UserService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 空间成员权限管理
 */
@Component
public class SpaceUserAuthManager {

    @Resource
    private UserService userService;

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private SpaceService spaceService;

    public static final SpaceUserAuthConfig SPACE_USER_AUTH_CONFIG;

    static {
        String json = ResourceUtil.readUtf8Str("biz/spaceUserAuthConfig.json");
        SPACE_USER_AUTH_CONFIG = JSONUtil.toBean(json, SpaceUserAuthConfig.class);
    }

    /**
     * 根据角色获取权限列表
     *
     * @param spaceUserRole
     * @return
     */
    public List<String> getPermissionsByRole(String spaceUserRole) {
        if (StrUtil.isBlank(spaceUserRole)) {
            return new ArrayList<>();
        }
        SpaceUserRole role = SPACE_USER_AUTH_CONFIG.getRoles()
                .stream()
                .filter(r -> r.getKey().equals(spaceUserRole))
                .findFirst()
                .orElse(null);
        if (role == null) {
            return new ArrayList<>();
        }
        return role.getPermissions();
    }


    /**
     * 获取权限列表
     *
     * @param space
     * @param loginUser
     * @return
     */
    public List<String> getSpacePermissions(User loginUser, Space space) {
        if (loginUser == null || space == null) {
            return new ArrayList<>();
        }
        // 管理员权限
        List<String> ADMIN_PERMISSIONS = getPermissionsByRole(SpaceRoleEnum.ADMIN.getValue());
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(space.getSpaceType());
        if (spaceTypeEnum == null) {
            return new ArrayList<>();
        }
        // 根据空间获取对应的权限
        switch (spaceTypeEnum) {
            case PRIVATE:
                // 私有空间，仅本人或管理员有所有权限
                if (space.getUserId().equals(loginUser.getId()) || userService.isAdmin(loginUser)) {
                    return ADMIN_PERMISSIONS;
                } else {
                    return new ArrayList<>();
                }
            case TEAM:
                // 团队空间，查询 SpaceUser 并获取角色和权限
                SpaceUser spaceUser = spaceUserService.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, space.getId())
                        .eq(SpaceUser::getUserId, loginUser.getId())
                        .one();
                if (spaceUser == null) {
                    return new ArrayList<>();
                } else {
                    return getPermissionsByRole(spaceUser.getSpaceRole());
                }
        }
        return new ArrayList<>();
    }

    public Space getRequiredSpace(Long spaceId) {
        ThrowUtils.throwIf(spaceId == null, ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        return space;
    }

    public List<String> getPicturePermissions(User user, Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        if (user == null) {
            return Collections.emptyList();
        }
        if (picture.getSpaceId() != null) {
            return getSpacePermissions(user, getRequiredSpace(picture.getSpaceId()));
        }
        if (user.getId().equals(picture.getUserId()) || userService.isAdmin(user)) {
            return getPermissionsByRole(SpaceRoleEnum.EDITOR.getValue());
        }
        return Collections.singletonList(SpaceUserPermissionConstant.PICTURE_VIEW);
    }

    public void requirePermission(List<String> permissions, String required) {
        ThrowUtils.throwIf(!permissions.contains(required), ErrorCode.NO_AUTH_ERROR);
    }
}
