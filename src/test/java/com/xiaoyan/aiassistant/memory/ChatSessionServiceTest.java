package com.xiaoyan.aiassistant.memory;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatSessionServiceTest {
    private final ChatMessageMapper mapper = mock(ChatMessageMapper.class);
    private final ShortTermMemoryService shortTermMemory = mock(ShortTermMemoryService.class);
    private final ChatSessionService service = new ChatSessionService(mapper, shortTermMemory);

    @Test
    void listsOnlyTheRequestedUsersSessionsWithFirstQuestionAsTitle() {
        LocalDateTime now = LocalDateTime.now();
        when(mapper.findAllByUserId("alice")).thenReturn(List.of(
                message(1L, "alice", "s1", "user", "How do I deploy?", now),
                message(2L, "alice", "s1", "assistant", "Use the deployment guide.", now.plusSeconds(1))));

        List<ChatSessionSummary> result = service.list("alice");

        assertThat(result).containsExactly(new ChatSessionSummary("s1", "How do I deploy?", 2, now.plusSeconds(1)));
        verify(mapper).findAllByUserId("alice");
    }

    @Test
    void resumesOnlyTheLatestFortyMessagesIntoTheUsersCacheKey() {
        List<ChatMessage> saved = new ArrayList<>();
        for (long i = 0; i < 45; i++) {
            saved.add(message(i, "alice", "session-a", "user", "message-" + i, LocalDateTime.now().plusSeconds(i)));
        }
        when(mapper.findByUserAndSession("alice", "session-a")).thenReturn(saved);

        List<ChatMessage> result = service.resume("alice", "session-a");

        assertThat(result).hasSize(45);
        verify(shortTermMemory).replace(eq("5:alice:session-a"), argThat(turns ->
                turns.size() == 40 && "message-5".equals(turns.get(0).content())));
    }

    @Test
    void deletesPersistedMessagesBeforeClearingOnlyThatUsersCache() {
        when(mapper.deleteByUserAndSession("alice", "session-a")).thenReturn(2);

        service.delete("alice", "session-a");

        verify(mapper).deleteByUserAndSession("alice", "session-a");
        verify(shortTermMemory).delete("5:alice:session-a");
    }

    private ChatMessage message(Long id, String user, String session, String role, String content, LocalDateTime at) {
        return new ChatMessage(id, user, session, role, content, at);
    }
}
