package com.spaceimage.backend.service;

import com.spaceimage.backend.service.UserService;
import com.spaceimage.backend.model.dto.user.UserUpdateRequest;
import com.spaceimage.backend.model.dto.user.UserAddRequest;
import com.spaceimage.backend.common.DeleteRequest;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.spaceimage.backend.model.dto.user.UserQueryRequest;
import com.spaceimage.backend.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.spaceimage.backend.model.vo.LoginUserVO;
import com.spaceimage.backend.model.vo.UserVO;

import java.util.Collection;
import java.util.Map;
import java.util.List;

/**
 * @description 针对表【user(用户)】的数据库操作Service
 * @createDate 2024-12-09 20:03:03
 */
public interface UserService extends IService<User> {

    /**
     * 用户注册
     *
     * @param userAccount   用户账户
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     * @return 新用户 id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 用户登录
     *
     * @param userAccount  用户账户
     * @param userPassword 用户密码
     * @return 脱敏后的用户信息
     */
    LoginUserVO userLogin(String userAccount, String userPassword);

    /**
     * 获取加密后的密码
     *
     * @param userPassword
     * @return
     */
    String getEncryptPassword(String userPassword);

    /**
     * 获取当前登录用户
     *
     * @return
     */
    User getLoginUser();

    /**
     * 获得脱敏后的登录用户信息
     *
     * @param user
     * @return
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 获得脱敏后的用户信息
     *
     * @param user
     * @return
     */
    UserVO getUserVO(User user);

    Map<Long, UserVO> getUserVOMap(Collection<Long> userIds);

    /**
     * 获得脱敏后的用户信息列表
     *
     * @param userList
     * @return 脱敏后的用户列表
     */
    List<UserVO> getUserVOList(List<User> userList);

    /**
     * 用户注销
     *
     * @return
     */
    boolean userLogout();

    /**
     * 获取查询条件
     * @param userQueryRequest
     * @return
     */
    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    /**
     * 是否为管理员
     *
     * @param user
     * @return
     */
    boolean isAdmin(User user);

    /**
     * 用户兑换会员（会员码兑换）
     */
    boolean exchangeVip(User user, String vipCode);
    Long addUser(UserAddRequest userAddRequest);

    User getUserById(long id);

    UserVO getUserVOById(long id);

    Boolean deleteUser(DeleteRequest deleteRequest);

    Boolean updateUser(UserUpdateRequest userUpdateRequest);

    Page<UserVO> listUserVOByPage(UserQueryRequest userQueryRequest);

}
