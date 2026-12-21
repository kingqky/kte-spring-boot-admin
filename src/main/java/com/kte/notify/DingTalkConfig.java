package com.kte.notify;

import com.kte.notify.dingtalk.dto.DingTalkAt;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.lang.Nullable;

/**
 * Created by EalenXie on 2021/10/26 10:00
 */
@Configuration
@ConfigurationProperties(DingTalkConfig.PREFIX)
public class DingTalkConfig {

    public static final String PREFIX = "ding-talk";

    /**
     * 调用钉钉通知的开关
     */
    private boolean startUp;

    private String url = "https://oapi.dingtalk.com/robot/send";

    private String accessToken;

    private String signKey;

    private DingTalkAt at;

    public boolean isStartUp() {
        return startUp;
    }

    public void setStartUp(boolean startUp) {
        this.startUp = startUp;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getSignKey() {
        return signKey;
    }

    public void setSignKey(String signKey) {
        this.signKey = signKey;
    }

    @Nullable
    public DingTalkAt getAt() {
        return at;
    }

    public void setAt(@Nullable DingTalkAt at) {
        this.at = at;
    }
}
