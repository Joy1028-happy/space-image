package com.spaceimage.backend;

import com.spaceimage.backend.exception.BusinessException;
import com.spaceimage.backend.manager.auth.SpaceUserAuthManager;
import com.spaceimage.backend.model.entity.Picture;
import com.spaceimage.backend.model.entity.Space;
import com.spaceimage.backend.model.entity.SpaceUser;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.model.enums.SpaceTypeEnum;
import com.spaceimage.backend.service.SpaceUserService;
import com.spaceimage.backend.service.UserService;
import org.junit.jupiter.api.Test;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import org.springframework.test.util.ReflectionTestUtils;

import static com.spaceimage.backend.manager.auth.model.SpaceUserPermissionConstant.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpacePermissionTest {
    private final SpaceUserAuthManager auth = new SpaceUserAuthManager();
    private final User user = new User();

    @Test
    void publicPicturePermissionsDependOnOwner() {
        ReflectionTestUtils.setField(auth, "userService", mock(UserService.class));
        user.setId(7L);
        Picture picture = new Picture();
        picture.setUserId(7L);
        assertTrue(auth.getPicturePermissions(user, picture).contains(PICTURE_EDIT));
        picture.setUserId(8L);
        assertTrue(auth.getPicturePermissions(user, picture).contains(PICTURE_VIEW));
        assertThrows(BusinessException.class, () ->
                auth.requirePermission(auth.getPicturePermissions(user, picture), PICTURE_DELETE));
    }

    @Test
    void membershipIsScopedToTargetSpace() {
        user.setId(7L);
        SpaceUserService members = mock(SpaceUserService.class);
        ReflectionTestUtils.setField(auth, "spaceUserService", members);
        SpaceUser editor = new SpaceUser();
        editor.setSpaceRole("editor");
        SpaceUser viewer = new SpaceUser();
        viewer.setSpaceRole("viewer");
        LambdaQueryChainWrapper<SpaceUser> query = mock(LambdaQueryChainWrapper.class);
        LambdaQueryChainWrapper<SpaceUser> first = mock(LambdaQueryChainWrapper.class);
        LambdaQueryChainWrapper<SpaceUser> second = mock(LambdaQueryChainWrapper.class);
        when(members.lambdaQuery()).thenReturn(query);
        when(query.eq(any(), eq(1L))).thenReturn(first);
        when(query.eq(any(), eq(2L))).thenReturn(second);
        when(first.eq(any(), eq(7L))).thenReturn(first);
        when(second.eq(any(), eq(7L))).thenReturn(second);
        when(first.one()).thenReturn(editor);
        when(second.one()).thenReturn(viewer);
        Space space = new Space();
        space.setSpaceType(SpaceTypeEnum.TEAM.getValue());
        space.setId(1L);
        assertTrue(auth.getSpacePermissions(user, space).contains(PICTURE_EDIT));
        space.setId(2L);
        assertFalse(auth.getSpacePermissions(user, space).contains(PICTURE_EDIT));
    }

    @Test
    void missingTargetDoesNotGrantWriteAccess() {
        assertThrows(BusinessException.class, () -> auth.getRequiredSpace(null));
        assertThrows(BusinessException.class, () -> auth.getPicturePermissions(user, null));
        assertThrows(BusinessException.class, () ->
                auth.requirePermission(auth.getSpacePermissions(user, null), SPACE_USER_MANAGE));
    }
}
