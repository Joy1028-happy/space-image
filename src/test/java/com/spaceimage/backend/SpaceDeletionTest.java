package com.spaceimage.backend;

import com.spaceimage.backend.exception.BusinessException;
import com.spaceimage.backend.common.DeleteRequest;
import com.spaceimage.backend.exception.ErrorCode;
import com.spaceimage.backend.model.entity.Space;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.enums.SpaceTypeEnum;
import com.spaceimage.backend.service.PictureService;
import com.spaceimage.backend.service.SpaceUserService;
import com.spaceimage.backend.service.UserService;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.spaceimage.backend.service.impl.SpaceServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 空间删除规则：空间下只要还有图片就不能删除；删除空间时同步清理成员记录
 */
class SpaceDeletionTest {

    private static final long SPACE_ID = 1L;
    private static final long OWNER_ID = 7L;

    /** 让 TransactionTemplate 在单元测试里直接同步执行回调 */
    private TransactionTemplate directTemplate() {
        return new TransactionTemplate() {
            @Override
            public <T> T execute(TransactionCallback<T> action) {
                return action.doInTransaction(null);
            }

            @Override
            public void executeWithoutResult(Consumer<org.springframework.transaction.TransactionStatus> action) {
                action.accept(null);
            }
        };
    }

    /** 构造一个“空间还有 N 张图片”的假 PictureService */
    @SuppressWarnings("unchecked")
    private PictureService pictureServiceWith(long pictureCount) {
        PictureService pictureService = mock(PictureService.class);
        LambdaQueryChainWrapper query = mock(LambdaQueryChainWrapper.class);
        when(pictureService.lambdaQuery()).thenReturn(query);
        when(query.eq(any(), any())).thenReturn(query);
        when(query.count()).thenReturn(pictureCount);
        return pictureService;
    }

    @SuppressWarnings("unchecked")
    private SpaceUserService spaceUserService() {
        SpaceUserService spaceUserService = mock(SpaceUserService.class);
        LambdaUpdateChainWrapper update = mock(LambdaUpdateChainWrapper.class);
        when(spaceUserService.lambdaUpdate()).thenReturn(update);
        when(update.eq(any(), any())).thenReturn(update);
        when(update.remove()).thenReturn(true);
        return spaceUserService;
    }

    private SpaceServiceImpl newSpaceService(long pictureCount, SpaceUserService members, boolean spaceExists) {
        SpaceServiceImpl spaceService = spy(new SpaceServiceImpl());
        PictureService pictureService = pictureServiceWith(pictureCount);
        UserService userService = mock(UserService.class);
        when(userService.getLoginUser()).thenReturn(owner());
        doReturn(spaceExists ? teamSpace() : null).when(spaceService).getById(SPACE_ID);
        doReturn(true).when(spaceService).removeById(SPACE_ID);
        ReflectionTestUtils.setField(spaceService, "pictureService", pictureService);
        ReflectionTestUtils.setField(spaceService, "userService", userService);
        ReflectionTestUtils.setField(spaceService, "spaceUserService", members);
        ReflectionTestUtils.setField(spaceService, "transactionTemplate", directTemplate());
        return spaceService;
    }

    private User owner() {
        User user = new User();
        user.setId(OWNER_ID);
        return user;
    }

    private Space teamSpace() {
        Space space = new Space();
        space.setId(SPACE_ID);
        space.setUserId(OWNER_ID);
        space.setSpaceType(SpaceTypeEnum.TEAM.getValue());
        return space;
    }

    private DeleteRequest deleteRequest(long id) {
        DeleteRequest request = new DeleteRequest();
        request.setId(id);
        return request;
    }

    @Test
    void spaceWithPicturesCannotBeDeleted() {
        SpaceUserService members = spaceUserService();
        SpaceServiceImpl spaceService = newSpaceService(1, members, true);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> spaceService.deleteSpace(deleteRequest(SPACE_ID)));
        assertEquals(ErrorCode.OPERATION_ERROR.getCode(), exception.getCode());
        verify(spaceService, never()).removeById(SPACE_ID);
        verify(members, never()).lambdaUpdate();
    }

    @Test
    void emptySpaceIsDeletedTogetherWithItsMembers() {
        SpaceUserService members = spaceUserService();
        SpaceServiceImpl spaceService = newSpaceService(0, members, true);
        assertEquals(true, spaceService.deleteSpace(deleteRequest(SPACE_ID)));
        verify(spaceService).removeById(SPACE_ID);
        verify(members).lambdaUpdate();
    }

    @Test
    void missingSpaceIsRejectedBeforeAnyDeletion() {
        SpaceUserService members = spaceUserService();
        SpaceServiceImpl spaceService = newSpaceService(0, members, false);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> spaceService.deleteSpace(deleteRequest(SPACE_ID)));
        assertEquals(ErrorCode.NOT_FOUND_ERROR.getCode(), exception.getCode());
        verify(spaceService, never()).removeById(SPACE_ID);
    }
}
