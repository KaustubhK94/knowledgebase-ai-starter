package com.knowledgebase.chat.dto;

import java.util.List;

public class ChatResponse {

    private Long conversationId;
    private String answer;
    private List<String> sources;

    public ChatResponse(Long conversationId, String answer, List<String> sources) {
        this.conversationId = conversationId;
        this.answer = answer;
        this.sources = sources;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getAnswer() {
        return answer;
    }

    public List<String> getSources() {
        return sources;
    }
}