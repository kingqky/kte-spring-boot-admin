package com.kte.notify;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kte.notify.dingtalk.dto.DingTalkAt;
import de.codecentric.boot.admin.server.domain.values.StatusInfo;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Created by EalenXie on 2021/11/26 9:42
 */
public class MonitorMsgGenerator {

    private MonitorMsgGenerator() {

    }


    private static final String SERVICE = "\uD83D\uDE80";
    private static final String ID = "\uD83C\uDD94";
    private static final String CLOCK = "\uD83D\uDD57";

    private static final String FACE_GRINNING = "\uD83D\uDE00";
    private static final String STATUS_SUCCESS = "✔️";


    private static final String FACE_FLUSHED = "\uD83D\uDE33";
    private static final String STATUS_DOWN = "⚠️";


    private static final String FACE_FROWNING = "\uD83D\uDE26";
    private static final String STATUS_OUT_OF_SERVICE = "⛔";

    private static final String FACE_SLEEPY = "\uD83D\uDE2A";
    private static final String STATUS_OFFLINE = "✋";

    private static final String FACE_WORRIED = "\uD83D\uDE1F";
    private static final String STATUS_RESTRICTED = "\uD83D\uDEAB";

    public static final ObjectMapper OBJECTMapper;

    static {
        OBJECTMapper = new ObjectMapper();
        OBJECTMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @SuppressWarnings("unchecked")
    public static String getDownMessage(Map<String, Object> details) {
        StringBuilder message = new StringBuilder("发现服务已经宕机,请及时检查消防节点。");
        for (Map.Entry<String, Object> entry : details.entrySet()) {
            if (entry.getValue() instanceof LinkedHashMap) {
                LinkedHashMap<String, Object> target = (LinkedHashMap<String, Object>) entry.getValue();
                if (target.get("status") != null && target.get("status").equals(StatusInfo.STATUS_DOWN)) {
                    message.append("\n\n").append(entry.getKey()).append(":");
                    try {
                        message.append(OBJECTMapper.writeValueAsString(entry.getValue()));
                    } catch (JsonProcessingException e) {
                        message.append(entry.getValue());
                    }
                }
            }
        }
        return message.toString();
    }


    public static MonitorMsg getMonitorMsg(String serviceName, String contentPath, String instanceId, String date, String at,String healthUrl) {
        MonitorMsg monitorMsg = new MonitorMsg();
        monitorMsg.setAtPerson(at);
        monitorMsg.setIdEmoji(ID);
        monitorMsg.setServiceName(serviceName);
        monitorMsg.setInstanceId(instanceId);
        monitorMsg.setTime(date);
        monitorMsg.setTimeEmoji(CLOCK);
        monitorMsg.setServiceEmoji(SERVICE);
        monitorMsg.setContextPath(contentPath);
        monitorMsg.setHealthUrl(healthUrl);
        return monitorMsg;
    }

    public static String getAtPersons(DingTalkAt dingRobotAt) {
        if (dingRobotAt != null) {
            StringBuilder at = new StringBuilder();
            for (String mobile : dingRobotAt.getAtMobiles()) {
                at.append("@").append(mobile);
            }
            return at.toString();
        }
        return null;
    }

    public static MonitorMsg genMonitorMessage(StatusInfo statusInfo, String contentPath,String serviceName, String instanceId, String date, String at,String healthUrl) {
        String status = statusInfo.getStatus();
        MonitorMsg monitorMsg = getMonitorMsg(serviceName, contentPath, instanceId, date, at,healthUrl);
        monitorMsg.setStatus(status);
        switch (status) {
            case StatusInfo.STATUS_UP:
                monitorMsg.setTitle("上线");
                monitorMsg.setFaceEmoji(FACE_GRINNING);
                monitorMsg.setStatusEmoji(STATUS_SUCCESS);
                monitorMsg.setColor("#006000");
                monitorMsg.setMessage("服务实例已经恢复正常上线");
                break;
            case StatusInfo.STATUS_DOWN:
                monitorMsg.setTitle("宕机");
                monitorMsg.setFaceEmoji(FACE_FLUSHED);
                monitorMsg.setStatusEmoji(STATUS_DOWN);
                monitorMsg.setColor("#408080");
                monitorMsg.setMessage(getDownMessage(statusInfo.getDetails()));
                break;
            case StatusInfo.STATUS_OUT_OF_SERVICE:
                monitorMsg.setTitle("停止运行");
                monitorMsg.setFaceEmoji(FACE_FROWNING);
                monitorMsg.setStatusEmoji(STATUS_OUT_OF_SERVICE);
                monitorMsg.setColor("#C4C400");
                monitorMsg.setMessage("请及时检查服务配置,并查看消防节点。");
                break;
            case StatusInfo.STATUS_OFFLINE:
                monitorMsg.setTitle("下线");
                monitorMsg.setFaceEmoji(FACE_SLEEPY);
                monitorMsg.setStatusEmoji(STATUS_OFFLINE);
                monitorMsg.setColor("#8E8E8E");
                monitorMsg.setMessage("请及时确认是否为正常下线,并检查网络");
                break;
            case StatusInfo.STATUS_RESTRICTED:
                monitorMsg.setTitle("受限制");
                monitorMsg.setFaceEmoji(FACE_WORRIED);
                monitorMsg.setStatusEmoji(STATUS_RESTRICTED);
                monitorMsg.setColor("#7E3D76");
                monitorMsg.setMessage("请及时服务节点的配置项,如数据库,Redis连接池等等。");
                break;
            default:
                break;
        }
        return monitorMsg;


    }

}
