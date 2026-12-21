package com.kte.notify.dingtalk.message;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.kte.notify.dingtalk.dto.ActionCard;

/**
 * Created by EalenXie on 2021/12/27 10:58
 */
public class ActionCardMessage extends DingRobotMessage {

    @JsonProperty("msgtype")
    private String msgType = "actionCard";

    public String getMsgType() {
        return msgType;
    }

    private ActionCard actionCard;

    public ActionCardMessage() {
    }

    public ActionCardMessage(ActionCard actionCard) {
        this.actionCard = actionCard;
    }

    public ActionCard getActionCard() {
        return actionCard;
    }

    public void setActionCard(ActionCard actionCard) {
        this.actionCard = actionCard;
    }
}
