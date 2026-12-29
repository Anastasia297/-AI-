package com.xiaoyan.aiassistant.chat;

import com.xiaoyan.aiassistant.memory.ConversationMemory;
import com.xiaoyan.aiassistant.memory.ChatSessionService;
import com.xiaoyan.aiassistant.memory.ShortTermMemoryService;
import com.xiaoyan.aiassistant.retrieval.HybridRetrievalService;
import com.xiaoyan.aiassistant.retrieval.RetrievalCandidate;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.util.List;

// 负责在线问答主链路编排。
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {
    private final ShortTermMemoryService shortTermMemoryService;
    private final ChatSessionService chatSessionService;
    private final QueryRewriteService queryRewriteService;
    private final HybridRetrievalService retrievalService;
    private final PromptBuilder promptBuilder;
    private final StreamingChatModel streamingChatModel;

    // 在线问答主流程：记忆读取、Query 重写、RAG 检索、流式生成、记忆更新。
    public Flux<String> stream(String authenticatedUserId, ChatRequest request) {
        String userId = authenticatedUserId;
        String sessionId = StringUtils.hasText(request.sessionId()) ? request.sessionId() : "default";
        if (sessionId.length() > 120 || !StringUtils.hasText(request.message())) {
            return Flux.error(new IllegalArgumentException("会话 ID 或问题内容无效"));
        }
        String memorySessionId = ChatSessionService.memoryKey(userId, sessionId);
        String message = request.message();
        return Flux.create(sink -> {
            ConversationMemory memory = shortTermMemoryService.get(memorySessionId);
            QueryRewriteResult rewrite = queryRewriteService.rewrite(message, memory);
            List<String> semanticQueries = rewrite.semanticQueries(message);
            List<RetrievalCandidate> longMemories = retrievalService.retrieveLongMemory(userId, semanticQueries);
            List<RetrievalCandidate> knowledge = retrievalService.retrieveKnowledge(
                    userId, semanticQueries, rewrite.keywordText(message));
            String prompt = promptBuilder.build(message, rewrite, memory, longMemories, knowledge);
            StringBuilder answer = new StringBuilder();
            streamingChatModel.chat(prompt, new StreamingChatResponseHandler() {
                // 收到流式片段后立即推给前端。
                @Override
                public void onPartialResponse(String partialResponse) {
                    answer.append(partialResponse);
                    sink.next(partialResponse);
                }

                // 完整回答结束后写入短期记忆。
                @Override
                public void onCompleteResponse(ChatResponse completeResponse) {
                    try {
                        shortTermMemoryService.append(memorySessionId, message, answer.toString());
                    } catch (RuntimeException ex) {
                        log.warn("Failed to update short-term memory for user {} and session {}: {}",
                                userId, sessionId, ex.getMessage());
                    }
                    try {
                        chatSessionService.append(userId, sessionId, message, answer.toString());
                    } catch (RuntimeException ex) {
                        log.warn("Failed to persist chat turn for user {} and session {}: {}",
                                userId, sessionId, ex.getMessage());
                    }
                    sink.complete();
                }

                // 模型调用异常时交给响应流向前端暴露。
                @Override
                public void onError(Throwable error) {
                    sink.error(error);
                }
            });
        });
    }

}
