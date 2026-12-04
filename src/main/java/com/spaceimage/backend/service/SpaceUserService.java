package com.spaceimage.backend.service;

import com.spaceimage.backend.service.SpaceUserService;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserEditRequest;
import com.spaceimage.backend.common.DeleteRequest;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserAddRequest;
import com.spaceimage.backend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.spaceimage.backend.model.entity.SpaceUser;
import com.baomidou.mybatisplus.extension.service.IService;
import com.spaceimage.backend.model.vo.SpaceUserVO;

import java.util.List;

/**
 * @description 针对表【space_user(空间用户关联)】的数据库操作Service
 * @createDate 2025-01-02 20:07:15
 */
public interface SpaceUserService extends IService<SpaceUser> {

    /**
     * 创建空间成员
     *
     * @param spaceUserAddRequest
     * @return
     */
    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);

    /**
     * 校验空间成员
     *
     * @param spaceUser
     * @param add       是否为创建时检验
     */
    void validSpaceUser(SpaceUser spaceUser, boolean add);

    /**
     * 获取空间成员包装类（单条）
     *
     * @param spaceUser
     * @return
     */
    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser);

    /**
     * 获取空间成员包装类（列表）
     *
     * @param spaceUserList
     * @return
     */
    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);

    /**
     * 获取查询对象
     *
     * @param spaceUserQueryRequest
     * @return
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);
    Long addManagedSpaceUser(SpaceUserAddRequest spaceUserAddRequest);

    Boolean deleteSpaceUser(DeleteRequest deleteRequest);

    SpaceUser getSpaceUser(SpaceUserQueryRequest spaceUserQueryRequest);

    List<SpaceUserVO> listSpaceUser(SpaceUserQueryRequest spaceUserQueryRequest);

    Boolean editSpaceUser(SpaceUserEditRequest spaceUserEditRequest);

    List<SpaceUserVO> listMyTeamSpace();

}
