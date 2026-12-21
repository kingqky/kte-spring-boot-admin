package com.kte.notify.wecom;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kte.notify.dingtalk.DingRobotAPI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.Map;

/**
 * 企业微信群机器人 API
 * 文档：https://developer.work.weixin.qq.com/document/path/91770
 */
public class WeComRobotAPI {

    private WeComRobotAPI() {
    }

    private static final Logger log = LoggerFactory.getLogger(WeComRobotAPI.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 发送 markdown 消息
     *
     * @param url        webhook 地址（不含 key）
     * @param key        群机器人 key
     * @param content    markdown 内容
     */
    public static void sendMarkdown(String url, String key, String content) {
        if (url == null || url.trim().isEmpty() || key == null || key.trim().isEmpty()) {
            log.warn("企业微信通知配置不完整，跳过发送。请检查 we-com.url 和 we-com.key");
            return;
        }
        Map<String, Object> markdown = new HashMap<>();
        markdown.put("content", content);
        Map<String, Object> body = new HashMap<>();
        body.put("msgtype", "markdown");
        body.put("markdown", markdown);
        try {
            String json = OBJECT_MAPPER.writeValueAsString(body);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> entity = new HttpEntity<>(json, headers);
            String targetUrl = url.trim() + "?key=" + key.trim();
            ResponseEntity<String> response = DingRobotAPI.REST_TEMPLATE.postForEntity(targetUrl, entity, String.class);
            String responseBody = response.getBody();
            if (responseBody != null) {
                JsonNode node = OBJECT_MAPPER.readTree(responseBody);
                int errcode = node.path("errcode").asInt(0);
                if (errcode != 0) {
                    log.warn("企业微信通知发送失败, errcode={}, errmsg={}", errcode, node.path("errmsg").asText());
                }
            }
        } catch (RestClientResponseException e) {
            log.warn("企业微信通知 HTTP 请求失败, status={}, body={}", e.getRawStatusCode(), e.getResponseBodyAsString());
        } catch (JsonProcessingException e) {
            log.warn("企业微信通知消息序列化/解析失败", e);
        } catch (Exception e) {
            log.warn("企业微信通知发送异常", e);
        }
    }
}
