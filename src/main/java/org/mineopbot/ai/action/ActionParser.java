package org.mineopbot.ai.action;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import org.mineopbot.MineOpBot;

import java.util.*;

/**
 * Action 解析器。
 *
 * <p>解析 AI 返回的 JSON 响应，提取消息和操作任务。</p>
 *
 * <h2>AI 响应格式</h2>
 * <pre>{@code
 * {
 *   "message": "回复给玩家的消息",
 *   "action": {
 *     "name": "command_execute",
 *     "params": { "command": "/tp @p 100 64 200" }
 *   }
 * }
 * }</pre>
 *
 * @author PYmili
 * @version 4.0
 * @since 1.0
 */
public final class ActionParser {

    private ActionParser() {
    }

    // ==================== 数据结构 ====================

    /**
     * 解析后的操作任务。
     *
     * @param name   操作名称
     * @param params 操作参数
     */
    public record ActionTask(String name, Map<String, Object> params) {
    }

    /**
     * 解析结果。
     *
     * @param message AI 回复给玩家的消息
     * @param tasks   解析出的操作任务列表
     */
    public record ParseResult(String message, List<ActionTask> tasks) {

        /**
         * 判断是否有操作需要执行。
         */
        public boolean hasActions() {
            return !tasks.isEmpty();
        }
    }

    // ==================== 主要解析方法 ====================

    /**
     * 解析 AI 响应。
     *
     * <p>AI 响应为纯 JSON 格式，包含 message 和 action 字段。</p>
     *
     * @param response AI 响应文本
     * @return 解析结果
     */
    public static ParseResult parseFromResponse(String response) {
        if (response == null || response.isBlank()) {
            return new ParseResult("", Collections.emptyList());
        }

        // 尝试清理响应（移除可能的 markdown 代码块标记）
        String cleanedResponse = cleanResponse(response);

        try {
            JsonElement element = JsonParser.parseString(cleanedResponse);

            if (!element.isJsonObject()) {
                MineOpBot.LOGGER.warn("[ActionParser] AI 响应不是 JSON 对象: {}", cleanedResponse);
                return new ParseResult(cleanedResponse, Collections.emptyList());
            }

            JsonObject obj = element.getAsJsonObject();

            // 提取 message 字段
            String message = extractMessage(obj);

            // 提取 action 字段
            List<ActionTask> tasks = extractActions(obj);

            return new ParseResult(message, tasks);

        } catch (JsonSyntaxException e) {
            MineOpBot.LOGGER.warn("[ActionParser] JSON 解析失败: {}", e.getMessage());
            // JSON 解析失败，返回原始文本作为消息
            return new ParseResult(cleanedResponse, Collections.emptyList());
        }
    }

    // ==================== 辅助方法 ====================

    /**
     * 清理响应文本。
     *
     * <p>移除可能的 markdown 代码块标记。</p>
     */
    private static String cleanResponse(String response) {
        String cleaned = response.trim();

        // 移除 markdown 代码块标记
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }

        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        return cleaned.trim();
    }

    /**
     * 提取 message 字段。
     */
    private static String extractMessage(JsonObject obj) {
        if (obj.has("message") && !obj.get("message").isJsonNull()) {
            return obj.get("message").getAsString();
        }
        return "";
    }

    /**
     * 提取 action 字段。
     *
     * <p>支持单个 action 对象或 action 数组。</p>
     */
    private static List<ActionTask> extractActions(JsonObject obj) {
        if (!obj.has("action") || obj.get("action").isJsonNull()) {
            return Collections.emptyList();
        }

        JsonElement actionElement = obj.get("action");

        // 处理数组形式的 action
        if (actionElement.isJsonArray()) {
            List<ActionTask> tasks = new ArrayList<>();
            for (JsonElement item : actionElement.getAsJsonArray()) {
                if (item.isJsonObject()) {
                    parseActionObject(item.getAsJsonObject()).ifPresent(tasks::add);
                }
            }
            return tasks;
        }

        // 处理单个 action 对象
        if (actionElement.isJsonObject()) {
            return parseActionObject(actionElement.getAsJsonObject())
                    .map(List::of)
                    .orElse(Collections.emptyList());
        }

        return Collections.emptyList();
    }

    /**
     * 解析单个 action 对象。
     */
    private static Optional<ActionTask> parseActionObject(JsonObject actionObj) {
        // 检查 name 字段
        if (!actionObj.has("name") || actionObj.get("name").isJsonNull()) {
            MineOpBot.LOGGER.warn("[ActionParser] action 缺少 name 字段");
            return Optional.empty();
        }

        String name = actionObj.get("name").getAsString();
        if (name == null || name.isBlank()) {
            MineOpBot.LOGGER.warn("[ActionParser] action name 为空");
            return Optional.empty();
        }

        // 检查操作是否存在
        if (!ActionManager.exists(name)) {
            MineOpBot.LOGGER.warn("[ActionParser] 操作不存在: {}", name);
            return Optional.empty();
        }

        // 提取 params
        Map<String, Object> params = new LinkedHashMap<>();
        if (actionObj.has("params") && !actionObj.get("params").isJsonNull()) {
            JsonObject paramsObj = actionObj.getAsJsonObject("params");
            for (String key : paramsObj.keySet()) {
                params.put(key, parseValue(paramsObj.get(key)));
            }
        }

        return Optional.of(new ActionTask(name, Collections.unmodifiableMap(params)));
    }

    /**
     * 解析 JSON 值为 Java 对象。
     */
    private static Object parseValue(JsonElement element) {
        if (element.isJsonNull()) {
            return null;
        }

        if (element.isJsonPrimitive()) {
            var p = element.getAsJsonPrimitive();
            if (p.isBoolean()) {
                return p.getAsBoolean();
            }
            if (p.isNumber()) {
                return p.getAsNumber();
            }
            return p.getAsString();
        }

        if (element.isJsonArray()) {
            List<Object> list = new ArrayList<>();
            for (JsonElement item : element.getAsJsonArray()) {
                list.add(parseValue(item));
            }
            return Collections.unmodifiableList(list);
        }

        if (element.isJsonObject()) {
            Map<String, Object> map = new LinkedHashMap<>();
            for (var entry : element.getAsJsonObject().entrySet()) {
                map.put(entry.getKey(), parseValue(entry.getValue()));
            }
            return Collections.unmodifiableMap(map);
        }

        return element.toString();
    }
}