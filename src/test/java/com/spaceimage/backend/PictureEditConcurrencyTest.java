package com.spaceimage.backend;

import com.spaceimage.backend.manager.websocket.PictureEditHandler;
import com.spaceimage.backend.model.entity.User;
import com.spaceimage.backend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PictureEditConcurrencyTest {
    private final PictureEditHandler handler = new PictureEditHandler();

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(handler, "userService", mock(UserService.class));
    }

    private WebSocketSession connect(String id, long userId) throws Exception {
        WebSocketSession session = mock(WebSocketSession.class);
        User user = new User();
        user.setId(userId);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("user", user);
        attributes.put("pictureId", 100L);
        when(session.getId()).thenReturn(id);
        when(session.getAttributes()).thenReturn(attributes);
        when(session.isOpen()).thenReturn(true);
        handler.afterConnectionEstablished(session);
        return session;
    }

    private void send(WebSocketSession session, String type) {
        try {
            handler.handleMessage(session, new TextMessage("{\"type\":\"" + type + "\"}"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private Object editor() {
        return ((Map<?, ?>) ReflectionTestUtils.getField(handler, "editorSessionIdsByPictureId")).get(100L);
    }

    @Test
    void sendsToOneConnectionAreSerialized() throws Exception {
        WebSocketSession session = connect("a", 7);
        editor();
        clearInvocations(session);
        CountDownLatch firstSendStarted = new CountDownLatch(1);
        CountDownLatch releaseFirstSend = new CountDownLatch(1);
        AtomicInteger activeSends = new AtomicInteger();
        AtomicInteger maximumConcurrentSends = new AtomicInteger();
        doAnswer(invocation -> {
            int active = activeSends.incrementAndGet();
            maximumConcurrentSends.accumulateAndGet(active, Math::max);
            if (firstSendStarted.getCount() > 0) {
                firstSendStarted.countDown();
                assertTrue(releaseFirstSend.await(5, TimeUnit.SECONDS));
            }
            activeSends.decrementAndGet();
            return null;
        }).when(session).sendMessage(any(TextMessage.class));

        CompletableFuture<Void> first = CompletableFuture.runAsync(() ->
                ReflectionTestUtils.invokeMethod(handler, "sendMessage", session, new TextMessage("first")));
        assertTrue(firstSendStarted.await(5, TimeUnit.SECONDS));
        CompletableFuture<Void> second = CompletableFuture.runAsync(() ->
                ReflectionTestUtils.invokeMethod(handler, "sendMessage", session, new TextMessage("second")));
        try {
            assertThrows(TimeoutException.class, () -> second.get(200, TimeUnit.MILLISECONDS));
            releaseFirstSend.countDown();
            CompletableFuture.allOf(first, second).get(5, TimeUnit.SECONDS);
        } finally {
            releaseFirstSend.countDown();
        }
        assertEquals(1, maximumConcurrentSends.get());
        verify(session, times(2)).sendMessage(any(TextMessage.class));
    }

    @Test
    void simultaneousRequestsGrantOneSessionEditingRights() throws Exception {
        WebSocketSession a = connect("a", 1);
        WebSocketSession b = connect("b", 2);
        CompletableFuture.allOf(CompletableFuture.runAsync(() -> send(a, "ENTER_EDIT")),
                CompletableFuture.runAsync(() -> send(b, "ENTER_EDIT"))).get(5, TimeUnit.SECONDS);
        Object owner = editor();
        assertTrue("a".equals(owner) || "b".equals(owner));
        WebSocketSession observer = "a".equals(owner) ? b : a;
        verify(observer).sendMessage(argThat(m -> m.getPayload().toString().contains("\"type\":\"ERROR\"")));
    }

    @Test
    void closingAnotherTabDoesNotReleaseEditor() throws Exception {
        WebSocketSession a = connect("a", 7);
        WebSocketSession b = connect("b", 7);
        send(a, "ENTER_EDIT");
        send(a, "ENTER_EDIT");
        send(b, "EXIT_EDIT");
        handler.afterConnectionClosed(b, CloseStatus.NORMAL);
        assertEquals("a", editor());
        send(a, "EXIT_EDIT");
        assertNull(editor());
    }

    @Test
    void disconnectReleasesEditorAndRemovesEmptyRoom() throws Exception {
        WebSocketSession a = connect("a", 7);
        send(a, "ENTER_EDIT");
        assertEquals("a", editor());
        when(a.isOpen()).thenReturn(false);
        handler.afterConnectionClosed(a, CloseStatus.NORMAL);
        assertTrue(((Map<?, ?>) ReflectionTestUtils.getField(handler, "editorSessionIdsByPictureId")).isEmpty());
        assertTrue(((Map<?, ?>) ReflectionTestUtils.getField(handler, "sessionsByPictureId")).isEmpty());
    }
}
