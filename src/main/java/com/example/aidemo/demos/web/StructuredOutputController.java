package com.example.aidemo.demos.web;

import com.example.aidemo.entity.StudentRecord;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StructuredOutputController {
    private final ChatClient qwenChatClient;
    public StructuredOutputController(ChatClient.Builder chatClientBuilder){
        this.qwenChatClient=chatClientBuilder.build();
    }
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/structuredoutput/chat")
    public StudentRecord chat(@RequestParam(name = "sname") String sname
                            ,@RequestParam(name="email") String email)
    {
        String stringTemplate = "学号1002，我叫{sname},大学专业软件工程,邮箱{email}";
        return qwenChatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text(stringTemplate)
                        .param("sname",sname)
                        .param("email",email))
                .call()
                .entity(StudentRecord.class);
    }

    @GetMapping("/structuredoutput/chat2")
    public StudentRecord chat2(@RequestParam(name = "text") String text)
    {
        String stringTemplate = text;
        return qwenChatClient.prompt()
                .user(promptUserSpec -> promptUserSpec.text(stringTemplate))
                .call()
                .entity(StudentRecord.class);
    }

    @GetMapping("/structuredoutput/chat3")
    public ResponseEntity<?> chat(@RequestParam String text) {

        String response = qwenChatClient.prompt()
                .system("""
                你是一个智能助手。根据用户输入的内容，按以下规则响应：
                
                规则1：如果用户输入包含【姓名、学号、专业、邮箱】这四个字段的完整信息，返回JSON格式：
                {"type":"student","data":{"name":"姓名","studentId":"学号","major":"专业","email":"邮箱"}}
                
                规则2：如果用户输入包含部分学生信息（缺少1-2个字段），返回：
                {"type":"incomplete","message":"信息不完整，缺少【缺失的字段】"}
                
                规则3：如果用户输入完全不包含学生信息（比如问候、闲聊、提问等），返回：
                {"type":"chat","message":"你正常的聊天回复内容"}
                
                注意：只返回上述JSON格式，不要添加任何额外解释。
                """)
                .user(text)
                .call()
                .content();

        // 解析JSON响应
        try {
            var jsonNode = objectMapper.readTree(response);
            String type = jsonNode.get("type").asText();

            switch (type) {
                case "student":
                    // 学生信息完整，返回StudentRecord对象
                    var data = jsonNode.get("data");
                    StudentRecord record = new StudentRecord(
                            data.get("name").asText(),
                            data.get("studentId").asText(),
                            data.get("major").asText(),
                            data.get("email").asText()
                    );
                    return ResponseEntity.ok(record);

                case "incomplete":
                    // 信息不完整，返回提示消息
                    return ResponseEntity.ok(jsonNode.get("message").asText());

                case "chat":
                    // 普通聊天，返回聊天回复
                    return ResponseEntity.ok(jsonNode.get("message").asText());

                default:
                    return ResponseEntity.ok(response);
            }
        } catch (Exception e) {
            // 解析失败，返回原始响应
            return ResponseEntity.ok(response);
        }
    }
}
