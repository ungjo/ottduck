package com.ottduck.config;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;	// ChannelInterceptor : WebSocket 연결 후에 클라이언트에서 보내는 메시지 검사
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;	//HandshakeInterceptor : WebSocket 연결되기 전에 요청 검사

import com.ottduck.dto.member.MemberDTO;
import com.ottduck.mapper.chat.ChatMemberMapper;
import com.ottduck.mapper.member.MemberMapper;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
@RequiredArgsConstructor
public class ChatSocketSecurity
        implements HandshakeInterceptor, ChannelInterceptor {

    private final ChatMemberMapper chatMemberMapper;
    private final MemberMapper memberMapper;
    
 // WebSocket 연결별 로그인 세션 정보 관리
    private final Map<String, Map<String, Object>> connectedSessions =
            new ConcurrentHashMap<>();

    // WebSocket 연결 시 로그인 세션 확인
    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {

        if (request instanceof ServletServerHttpRequest servletRequest) {

            HttpSession session =
                    servletRequest.getServletRequest().getSession(false);

            if (session != null) {
                try {
                    if (session.getAttribute("loginMember")
                            instanceof MemberDTO member) {

                        attributes.put("ottduckSession", session);
                        attributes.put("ottduckMemberId", member.getMemberId());

                        getAuthenticatedMemberId(attributes);
                        return true;
                    }
                } catch (IllegalStateException | AccessDeniedException e) {
                    // 만료된 세션 또는 접근할 수 없는 회원
                }
            }
        }

        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return false;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
    }

    // 서버에 저장된 실제 로그인 회원 확인
    public int getAuthenticatedMemberId(Map<String, Object> attributes) {

        if (attributes == null
                || !(attributes.get("ottduckSession") instanceof HttpSession session)
                || !(attributes.get("ottduckMemberId") instanceof Integer memberId)) {

            throw new AccessDeniedException("로그인이 필요합니다.");
        }

        try {
            if (!(session.getAttribute("loginMember") instanceof MemberDTO member)
                    || member.getMemberId() != memberId) {

                throw new AccessDeniedException("유효하지 않은 로그인 세션입니다.");
            }
        } catch (IllegalStateException e) {
            throw new AccessDeniedException("만료된 로그인 세션입니다.");
        }

        MemberDTO currentMember = memberMapper.findById(memberId);

        if (currentMember == null
                || !"정상".equals(currentMember.getMemberDeleteStatus())) {

            throw new AccessDeniedException("사용할 수 없는 계정입니다.");
        }

        return memberId;
    }

    // 실제 채팅방 참여 여부 확인
    public void requireRoomMember(int chatroomId, int memberId) {

        if (chatroomId <= 0
                || chatMemberMapper.selectChatMemberRole(chatroomId, memberId) == null) {

            throw new AccessDeniedException("채팅방 접근 권한이 없습니다.");
        }
    }

 // 클라이언트의 STOMP 요청 검사
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {

        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
        StompCommand command = accessor.getCommand();

        // 연결 종료, 구독 해제 및 제어 메시지 허용
        if (command == null
                || command == StompCommand.DISCONNECT
                || command == StompCommand.UNSUBSCRIBE) {

            return message;
        }

        // 서버에 저장된 실제 로그인 회원 확인
        int memberId =
                getAuthenticatedMemberId(accessor.getSessionAttributes());

        String destination = accessor.getDestination();

        // WebSocket 연결 정보 저장
        if (command == StompCommand.CONNECT
                || command == StompCommand.STOMP) {

            String sessionId = accessor.getSessionId();

            if (sessionId == null) {
                throw new AccessDeniedException("유효하지 않은 연결입니다.");
            }

            connectedSessions.put(sessionId, Map.of(
                    "ottduckSession",
                    accessor.getSessionAttributes().get("ottduckSession"),
                    "ottduckMemberId", memberId
            ));

            return message;
        }

        // 메시지 전송 경로 검사
        if (command == StompCommand.SEND) {

            if ("/pub/chat/message".equals(destination)) {
                return message;
            }

            throw new AccessDeniedException("허용되지 않은 전송 경로입니다.");
        }

        // 메시지 구독 권한 검사
        if (command == StompCommand.SUBSCRIBE) {

            // 채팅방 목록 및 본인의 개인 알림 구독 허용
            if ("/sub/chatroom-list".equals(destination)
                    || ("/sub/member/" + memberId + "/notice").equals(destination)
                    || ("/sub/member/" + memberId + "/alert").equals(destination)) {

                return message;
            }

            // 참여 중인 채팅방만 구독 허용
            if (destination != null
                    && destination.matches("/sub/chatroom/[0-9]+")) {

                int chatroomId = Integer.parseInt(
                        destination.substring("/sub/chatroom/".length()));

                requireRoomMember(chatroomId, memberId);
                return message;
            }
        }

        throw new AccessDeniedException("허용되지 않은 요청입니다.");
    }
    
 // 서버에서 클라이언트로 전달되는 메시지의 수신 권한 검사
    public Message<?> checkOutboundMessage(Message<?> message) {

        SimpMessageHeaderAccessor accessor =
                SimpMessageHeaderAccessor.wrap(message);

        // 연결 응답 및 제어 메시지는 그대로 전달
        if (accessor.getMessageType() != SimpMessageType.MESSAGE) {
            return message;
        }

        String sessionId = accessor.getSessionId();
        String destination = accessor.getDestination();

        if (sessionId == null || destination == null) {
            return null;
        }

        Map<String, Object> attributes =
                connectedSessions.get(sessionId);

        try {
            // 로그인 및 계정 상태 재검증
            int memberId = getAuthenticatedMemberId(attributes);

            // 채팅방 목록 및 본인의 개인 알림
            if ("/sub/chatroom-list".equals(destination)
                    || ("/sub/member/" + memberId + "/notice").equals(destination)
                    || ("/sub/member/" + memberId + "/alert").equals(destination)) {

                return message;
            }

            // 현재 참여 중인 채팅방의 메시지만 수신 허용
            if (destination.matches("/sub/chatroom/[0-9]+")) {

                int chatroomId = Integer.parseInt(
                        destination.substring("/sub/chatroom/".length()));

                requireRoomMember(chatroomId, memberId);

                return message;
            }

        } catch (AccessDeniedException | NumberFormatException e) {
            // 수신 권한이 없는 경우 메시지 차단
            return null;
        }

        return null;
    }
    
// WebSocket 연결 종료 시 저장된 연결 정보 제거
    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {

        connectedSessions.remove(event.getSessionId());
    }
}