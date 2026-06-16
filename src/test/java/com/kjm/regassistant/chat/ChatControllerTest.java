package com.kjm.regassistant.chat;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ChatService chatService;

    @Test
    void happyPath_returns200WithReply() throws Exception {
        when(chatService.reply(any()))
                .thenReturn("DORA renforce la resilience operationnelle du secteur financier.");

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Explique DORA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value(Matchers.containsString("DORA")));
    }

    @Test
    void emptyMessage_returns400() throws Exception {
        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJson_returns400() throws Exception {
        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void oversizeMessage_returns400() throws Exception {
        String huge = "a".repeat(ChatDtos.MAX_MESSAGE_LENGTH + 1);
        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"" + huge + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ollamaUnreachable_returns503() throws Exception {
        when(chatService.reply(any()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Explique DORA\"}"))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void ollamaModelError_returns502() throws Exception {
        when(chatService.reply(any()))
                .thenThrow(new NonTransientAiException("404 model not found"));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Explique DORA\"}"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void emptyModelReply_returns502() throws Exception {
        when(chatService.reply(any()))
                .thenThrow(new IllegalStateException("réponse vide du modèle"));

        mvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Explique DORA\"}"))
                .andExpect(status().isBadGateway());
    }
}
