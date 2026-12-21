package com.kte.notify.dingtalk.message;


import com.kte.notify.dingtalk.dto.DingTalkAt;

/**
 * Created by EalenXie on 2021/12/27 9:23
 */
public abstract class DingRobotMessage {

    private DingTalkAt at;

    public DingTalkAt getAt() {
        return at;
    }

    public void setAt(DingTalkAt at) {
        this.at = at;
    }
}
