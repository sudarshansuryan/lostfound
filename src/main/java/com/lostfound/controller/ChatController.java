package com.lostfound.controller;

import com.lostfound.service.ChatbotService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatbotService chatbot;

    public ChatController(ChatbotService chatbot) {
        this.chatbot = chatbot;
    }

    @PostMapping
    public Map<String, String> chat(@RequestBody Map<String, String> body) {
        return Map.of("reply", chatbot.reply(body.get("message")));
    }
}
