package com.spaceimage.backend.service;

import java.util.List;
import com.spaceimage.backend.service.SpaceService;
import com.spaceimage.backend.model.dto.space.SpaceUpdateRequest;
import com.spaceimage.backend.model.dto.space.SpaceLevel;
import com.spaceimage.backend.model.dto.space.SpaceEditRequest;
import com.spaceimage.backend.common.DeleteRequest;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.spaceimage.backend.model.dto.space.SpaceAddRequest;
import com.spaceimage.backend.model.dto.space.SpaceQueryRequest;
import com.spaceimage.backend.model.entity.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.vo.SpaceVO;


/**
 * @description 针对表【space(空间)】的数据库操作Service
 * @createDate 2024-12-18 19:53:34
 */
public interface SpaceService extends IService<Space> {

    /**
     * 创建空间
     *
     * @param spaceAddRequest
     * @param loginUser
     * @return
     */
    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    /**
     * 校验空间
     *
     * @param space
     * @param add   是否为创建时检验
     */
    void validSpace(Space space, boolean add);

    /**
     * 获取空间包装类（单条）
     *
     * @param space
     * @return
     */
    SpaceVO getSpaceVO(Space space);

    /**
     * 获取空间包装类（分页）
     *
     * @param spacePage
     * @return
     */
    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage);

    /**
     * 获取查询对象
     *
     * @param spaceQueryRequest
     * @return
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    /**
     * 根据空间级别填充空间对象
     *
     * @param space
     */
    void fillSpaceBySpaceLevel(Space space);

    /**
     * 校验空间权限
     *
     * @param loginUser
     * @param space
     */
    void checkSpaceAuth(User loginUser, Space space);
    Boolean deleteSpace(DeleteRequest deleteRequest);

    Boolean updateSpace(SpaceUpdateRequest spaceUpdateRequest);

    Space getSpaceById(long id);

    SpaceVO getSpaceVOById(long id);

    Page<Space> listSpaceByPage(SpaceQueryRequest spaceQueryRequest);

    Page<SpaceVO> listSpaceVOByPage(SpaceQueryRequest spaceQueryRequest);

    Boolean editSpace(SpaceEditRequest spaceEditRequest);

    List<SpaceLevel> listSpaceLevel();

}
