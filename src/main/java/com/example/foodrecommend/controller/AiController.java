package com.example.foodrecommend.controller;

import com.example.foodrecommend.service.CozeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private CozeService cozeService;

    @Value("${coze.api.bot.recommend}")
    private String recommendBotId;
    @Value("${coze.api.bot.route}")
    private String routeBotId;
    @Value("${coze.api.bot.budget}")
    private String budgetBotId;
    @Value("${coze.api.bot.avoid-pit}")
    private String avoidPitBotId;

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestParam String botType, @RequestBody String userMessage) {
        String botId = getBotIdByType(botType);
        if (botId == null) {
            return Flux.just("event: error\ndata: 无效的智能体类型\n\n");
        }

        // 直接转发 Coze 的原始数据，不做任何解析
        return cozeService.chatStream(botId, userMessage)
                .map(rawData -> {
                    System.out.println("📤 转发数据: " + rawData);  // 添加这行
                    if (rawData.startsWith("event:") || rawData.startsWith("data:")) {
                        return rawData + "\n";
                    }
                    return "data: " + rawData + "\n\n";
                });
    }

    private String getBotIdByType(String botType) {
        return switch (botType) {
            case "recommend" -> recommendBotId;
            case "route" -> routeBotId;
            case "budget" -> budgetBotId;
            case "avoidPit" -> avoidPitBotId;
            default -> null;
        };
    }
}