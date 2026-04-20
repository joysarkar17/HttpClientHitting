package com.erevmax.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class HttpControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        HttpController controller = new HttpController();
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    /**
     * Test GET /api/hello
     */
    @Test
    void testHelloEndpoint() throws Exception {

        mockMvc.perform(get("/api/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello Joy!"));
    }

}