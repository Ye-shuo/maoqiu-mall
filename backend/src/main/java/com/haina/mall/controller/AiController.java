package com.haina.mall.controller;

import com.haina.mall.mapper.PetMapper;
import com.haina.mall.mapper.PetVaccineMapper;
import com.haina.mall.mapper.ProductMapper;
import com.haina.mall.service.PetTool;
import com.haina.mall.service.ProductTool;
import com.haina.mall.util.UserUtil;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class AiController {

    @Autowired
    private OpenAiChatModel chatModel;

    @Autowired
    private ProductTool productTool;

    @Autowired
    private PetMapper petMapper;

    @Autowired
    private PetVaccineMapper petVaccineMapper;

    @Autowired
    private ProductMapper productMapper;

    @GetMapping(value = "ai/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(String question) {
        // 在请求线程上取 userId，后续工具在 Reactor 线程执行时就不再依赖 Sa-Token 上下文
        int userId = UserUtil.getCurrentUserId();
        PetTool petTool = new PetTool(petMapper, petVaccineMapper, productMapper, userId);

        ChatClient client = ChatClient.builder(chatModel)
                .defaultSystem("你是「毛球日记」商城的宠物顾问，负责售前选购建议和售后问题解答。"
                        + "回答前优先调用工具查询用户的宠物档案、疫苗到期情况和在售商品；"
                        + "涉及用药、疾病诊断时提醒用户及时就医，不要给出处方。回答控制在150字以内，语气亲切。")
                .defaultTools(productTool, petTool)
                .build();
        return client.prompt().user(question).stream().content();
    }
}
