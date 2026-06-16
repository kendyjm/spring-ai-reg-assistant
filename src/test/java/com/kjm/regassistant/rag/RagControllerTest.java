package com.kjm.regassistant.rag;

import com.kjm.regassistant.rag.RagDtos.AskResponse;
import com.kjm.regassistant.rag.RagDtos.Source;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RagController.class)
class RagControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    RagService ragService;

    @Test
    void ask_returns200WithAnswerAndSources() throws Exception {
        when(ragService.ask(any())).thenReturn(new AskResponse(
                "DORA vise la résilience opérationnelle numérique du secteur financier.",
                List.of(new Source("dora.md", "DORA établit un cadre de résilience..."))));

        mvc.perform(post("/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Quel est l'objectif de DORA ?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty())
                .andExpect(jsonPath("$.sources[0].source").value("dora.md"));
    }

    @Test
    void emptyQuestion_returns400() throws Exception {
        mvc.perform(post("/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void backendUnavailable_returns503() throws Exception {
        when(ragService.ask(any()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mvc.perform(post("/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Quel est l'objectif de DORA ?\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
