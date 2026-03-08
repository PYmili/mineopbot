package org.mineopbot.ai.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UserMessageCommandParser {

    private static final Pattern COMMAND_PATTERN = Pattern
            .compile("/(\\w+)?");

    public enum CommandType {

        UIM("uim"),

        UNKNOWN("");

        private final String command;

        CommandType(String command) {
            this.command = command;
        }

        public static CommandType fromString(String cmd) {
            for (CommandType type : values()) {
                if (type.command.equalsIgnoreCase(cmd)) {
                    return type;
                }
            }
            return UNKNOWN;
        }
    }

    /**
     * @param rawMessage     原始完整消息
     * @param type           识别到的命令类型
     * @param isValidCommand 是否为有效命令
     */
    public record ParseResult(String rawMessage, CommandType type, boolean isValidCommand) {
    }

    /**
     * 解析消息字符串，识别命令前缀
     *
     * @param message 原始消息
     * @return 解析结果
     */
    public static ParseResult parse(String message) {
        if (message == null || message.isEmpty()) {
            return new ParseResult(message, CommandType.UNKNOWN, false);
        }

        // 去除首尾空格
        String trimmed = message.trim();

        Matcher matcher = COMMAND_PATTERN.matcher(trimmed);

        if (matcher.find()) {
            // 命令名（如 uim）
            String cmd = matcher.group(1);

            CommandType type = CommandType.fromString(cmd);
            boolean isValid = type != CommandType.UNKNOWN;

            return new ParseResult(message, type, isValid);
        }

        // 不是命令格式
        return new ParseResult(message, CommandType.UNKNOWN, false);
    }

    /**
     * 快速检查是否为特定命令
     *
     * @param message 原始消息
     * @param type 要检查的命令类型
     * @return 是否匹配
     */
    public static boolean isCommand(String message, CommandType type) {
        ParseResult result = parse(message);
        return result.isValidCommand && result.type == type;
    }

}
