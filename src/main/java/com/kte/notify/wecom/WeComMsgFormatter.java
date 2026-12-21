package com.kte.notify.wecom;

import com.kte.notify.MonitorMsg;
import de.codecentric.boot.admin.server.domain.values.StatusInfo;

/**
 * 将 MonitorMsg 格式化为企业微信 markdown 消息
 * 企业微信仅支持 <font color="info|comment|warning"> 三种颜色，与钉钉的十六进制颜色不同，故单独格式化
 */
public class WeComMsgFormatter {

    private WeComMsgFormatter() {
    }

    public static String format(MonitorMsg msg) {
        StringBuilder sb = new StringBuilder();
        sb.append("#### 服务状态发布\n\n");
        String statusColor = statusColor(msg.getStatus());
        if (notBlank(msg.getAtPerson())) {
            sb.append("<font color=\"warning\">通知").append(msg.getFaceEmoji()).append(" : ")
                    .append(msg.getAtPerson()).append("</font>\n\n");
        }
        if (notBlank(msg.getNamespace())) {
            sb.append("<font color=\"info\">命名空间\uD83C\uDF10 : ").append(msg.getNamespace()).append("</font>\n\n");
        }
        String name = msg.getContextPath() != null
                ? String.format("[%s](%s/applications/%s)", msg.getServiceName(), msg.getContextPath(), msg.getServiceName())
                : msg.getServiceName();
        sb.append("<font color=\"info\">服务").append(msg.getServiceEmoji()).append(" : ").append(name).append("</font>\n\n");

        String details = msg.getContextPath() != null
                ? String.format("[%s](%s/instances/%s/details)", msg.getInstanceId(), msg.getContextPath(), msg.getInstanceId())
                : msg.getInstanceId();
        sb.append("<font color=\"comment\">实例").append(msg.getIdEmoji()).append(" : ").append(details).append("</font>\n\n");

        String healthUrl = msg.getHealthUrl();
        String hostText = healthUrl;
        if (healthUrl != null && healthUrl.contains("//")) {
            String substring = healthUrl.substring(healthUrl.indexOf("//") + 2);
            int slash = substring.indexOf("/");
            if (slash > -1) {
                hostText = String.format("[%s](%s)", substring.substring(0, slash), healthUrl);
            }
        }
        sb.append("<font color=\"comment\">主机\uD83D\uDCDD : ").append(hostText).append("</font>\n\n");
        sb.append("<font color=\"comment\">时间").append(msg.getTimeEmoji()).append(" : ").append(msg.getTime()).append("</font>\n\n");
        sb.append("<font color=\"").append(statusColor).append("\">状态").append(msg.getStatusEmoji()).append(" : ")
                .append(msg.getStatus()).append("</font>\n\n");
        if (msg.getMessage() != null) {
            sb.append(msg.getMessage());
        }
        return sb.toString();
    }

    private static String statusColor(String status) {
        if (StatusInfo.STATUS_UP.equals(status)) {
            return "info";
        }
        if (StatusInfo.STATUS_DOWN.equals(status) || "DEAD".equals(status) || "DE_REGISTERED".equals(status)) {
            return "warning";
        }
        return "comment";
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
