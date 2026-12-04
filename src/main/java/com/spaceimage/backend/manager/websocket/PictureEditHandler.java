package com.spaceimage.backend.manager.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.spaceimage.backend.manager.websocket.model.PictureEditActionEnum;
import com.spaceimage.backend.manager.websocket.model.PictureEditMessageTypeEnum;
import com.spaceimage.backend.manager.websocket.model.PictureEditRequestMessage;
import com.spaceimage.backend.manager.websocket.model.PictureEditResponseMessage;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图片编辑 WebSocket 处理器
 */
@Component
@Slf4j
public class PictureEditHandler extends TextWebSocketHandler {

    @Resource
    private UserService userService;

    // 同一图片的回调共用一把锁，不同图片可以由不同 I/O 线程并行处理。
    private final Object[] pictureLocks = new Object[64];
    private final Map<Long, String> editorSessionIdsByPictureId = new ConcurrentHashMap<>();
    private final Map<Long, Set<WebSocketSession>> sessionsByPictureId = new ConcurrentHashMap<>();
    private static final String SEND_LOCK_ATTRIBUTE = "pictureEditSendLock";

    private static final ObjectMapper MESSAGE_MAPPER = createMessageMapper();

    public PictureEditHandler() {
        for (int i = 0; i < pictureLocks.length; i++) {
            pictureLocks[i] = new Object();
        }
    }

    private Object lockForPicture(Long pictureId) {
        return pictureLocks[Math.floorMod(Long.hashCode(pictureId), pictureLocks.length)];
    }

    private static ObjectMapper createMessageMapper() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        return new ObjectMapper().registerModule(module);
    }

    private PictureEditResponseMessage buildResponseMessage(PictureEditMessageTypeEnum messageType, String message, User user) {
        PictureEditResponseMessage response = new PictureEditResponseMessage();
        response.setType(messageType.getValue());
        response.setMessage(message);
        response.setUser(userService.getUserVO(user));
        return response;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        session.getAttributes().put(SEND_LOCK_ATTRIBUTE, new Object());
        Long pictureId = getSessionPictureId(session);
        synchronized (lockForPicture(pictureId)) {
            if (!session.isOpen()) {
                return;
            }
            sessionsByPictureId.computeIfAbsent(pictureId, ignored -> ConcurrentHashMap.newKeySet())
                    .add(session);
            User user = getSessionUser(session);
            broadcastToPicture(pictureId, buildResponseMessage(PictureEditMessageTypeEnum.INFO, user.getUserName() + " 加入编辑", user), null);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        PictureEditRequestMessage editRequest = JSONUtil.toBean(message.getPayload(), PictureEditRequestMessage.class);
        synchronized (lockForPicture(getSessionPictureId(session))) {
            if (session.isOpen()) {
                handleEditMessage(session, editRequest);
            }
        }
    }

    private void handleEditMessage(WebSocketSession session, PictureEditRequestMessage editRequest) {
        PictureEditMessageTypeEnum messageType = PictureEditMessageTypeEnum.getEnumByValue(editRequest.getType());
        Long pictureId = getSessionPictureId(session);
        User user = getSessionUser(session);
        if (messageType == null) {
            sendErrorMessage(session, "消息类型错误");
            return;
        }
        switch (messageType) {
            case ENTER_EDIT:
                String currentEditorSessionId = editorSessionIdsByPictureId.putIfAbsent(pictureId, session.getId());
                if (currentEditorSessionId == null) {
                    PictureEditResponseMessage enterResponse = buildResponseMessage(messageType, user.getUserName() + " 开始编辑图片", user);
                    enterResponse.setEditor(false);
                    broadcastToPicture(pictureId, enterResponse, session);
                    enterResponse.setEditor(true);
                    sendMessage(session, enterResponse);
                } else if (!currentEditorSessionId.equals(session.getId())) {
                    sendErrorMessage(session, "当前图片已有编辑者，请稍后再试");
                }
                break;
            case EDIT_ACTION:
                if (!session.getId().equals(editorSessionIdsByPictureId.get(pictureId))) {
                    return;
                }
                PictureEditActionEnum action = PictureEditActionEnum.getEnumByValue(editRequest.getEditAction());
                if (action == null) {
                    sendErrorMessage(session, "无效的编辑动作");
                    return;
                }
                PictureEditResponseMessage actionResponse = buildResponseMessage(messageType, user.getUserName() + " 执行 " + action.getText(), user);
                actionResponse.setEditAction(editRequest.getEditAction());
                broadcastToPicture(pictureId, actionResponse, session);
                break;
            case EXIT_EDIT:
                releaseEditingSession(session);
                break;
            default:
                sendErrorMessage(session, "消息类型错误");
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        synchronized (lockForPicture(getSessionPictureId(session))) {
            removeSessionFromPicture(session);
        }
    }

    private void removeSessionFromPicture(WebSocketSession session) {
        Long pictureId = getSessionPictureId(session);
        Set<WebSocketSession> pictureSessions = sessionsByPictureId.get(pictureId);
        if (pictureSessions == null || !pictureSessions.remove(session)) {
            return;
        }
        releaseEditingSession(session);
        if (pictureSessions.isEmpty()) {
            sessionsByPictureId.remove(pictureId);
        }
        User user = getSessionUser(session);
        broadcastToPicture(pictureId, buildResponseMessage(PictureEditMessageTypeEnum.INFO, user.getUserName() + " 离开编辑", user), null);
    }

    private void releaseEditingSession(WebSocketSession session) {
        Long pictureId = getSessionPictureId(session);
        if (editorSessionIdsByPictureId.remove(pictureId, session.getId())) {
            User user = getSessionUser(session);
            broadcastToPicture(pictureId, buildResponseMessage(PictureEditMessageTypeEnum.EXIT_EDIT, user.getUserName() + " 退出编辑图片", user), null);
        }
    }

    private Long getSessionPictureId(WebSocketSession session) {
        return (Long) session.getAttributes().get("pictureId");
    }

    private User getSessionUser(WebSocketSession session) {
        return (User) session.getAttributes().get("user");
    }

    private void sendErrorMessage(WebSocketSession session, String message) {
        sendMessage(session, buildResponseMessage(PictureEditMessageTypeEnum.ERROR, message, getSessionUser(session)));
    }

    private void broadcastToPicture(Long pictureId, PictureEditResponseMessage message, WebSocketSession excludedSession) {
        Set<WebSocketSession> pictureSessions = sessionsByPictureId.get(pictureId);
        if (CollUtil.isEmpty(pictureSessions)) {
            return;
        }
        TextMessage textMessage = serializeMessage(message);
        for (WebSocketSession session : pictureSessions) {
            if (session != excludedSession) {
                sendMessage(session, textMessage);
            }
        }
    }

    private TextMessage serializeMessage(PictureEditResponseMessage message) {
        try {
            return new TextMessage(MESSAGE_MAPPER.writeValueAsString(message));
        } catch (IOException e) {
            throw new IllegalStateException("无法序列化编辑消息", e);
        }
    }

    private void sendMessage(WebSocketSession session, PictureEditResponseMessage message) {
        sendMessage(session, serializeMessage(message));
    }

    private void sendMessage(WebSocketSession session, TextMessage textMessage) {
        try {
            Object sendLock = session.getAttributes().get(SEND_LOCK_ATTRIBUTE);
            synchronized (sendLock) {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            }
        } catch (IOException | IllegalStateException e) {
            log.warn("编辑消息发送失败，session={}", session.getId(), e);
        }
    }
}

