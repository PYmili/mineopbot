package org.mineopbot.ai.action;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.network.ServerPlayerEntity;
import org.mineopbot.ai.action.command.ExecuteCommandAction;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Action 管理器。
 *
 * <p>提供 AI 操作的注册、查询、执行和统计功能。作为 AI 与 Minecraft 操作交互的桥梁，
 * 提供完整的操作管理能力。</p>
 *
 * <h2>核心功能</h2>
 * <ul>
 *   <li>注册管理 - 注册、注销、查询操作</li>
 *   <li>执行操作 - 解析参数并执行指定操作（通过回调返回结果）</li>
 *   <li>AI 交互 - 获取操作描述、参数验证、操作列表</li>
 *   <li>统计分析 - 操作统计、类别统计</li>
 * </ul>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 执行操作
 * ActionManager.execute(player, "command_execute", params, callback);
 *
 * // 获取操作描述（供 AI 理解）
 * String description = ActionManager.getActionDescription("command_execute");
 *
 * // 获取所有可用操作信息（供 AI 选择）
 * String actionsJson = ActionManager.getAllActionsInfo();
 *
 * // 按类别获取操作
 * List<MineOpBotAction> actions = ActionManager.getByCategory("command");
 * }</pre>
 *
 * @author PYmili
 * @version 3.0
 * @since 1.0
 */
public final class ActionManager {

    /**
     * 操作存储 Map。
     * Key: 操作名称, Value: 操作实例
     */
    private static final Map<String, MineOpBotAction> ACTIONS = new HashMap<>();

    /**
     * JSON 序列化器。
     */
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ActionManager() {
    }

    // ==================== 静态初始化 ====================

    static {
        registerDefaults();
    }

    /**
     * 注册内置的默认操作。
     */
    private static void registerDefaults() {
        register(new ExecuteCommandAction());
    }

    // ==================== 注册管理 ====================

    /**
     * 注册一个操作。
     *
     * @param action 要注册的操作
     * @return 注册成功返回 {@code true}
     */
    public static boolean register(MineOpBotAction action) {
        if (action == null) {
            return false;
        }
        ACTIONS.put(action.getName(), action);
        return true;
    }

    /**
     * 批量注册操作。
     *
     * @param actions 要注册的操作列表
     * @return 成功注册的数量
     */
    public static int registerAll(MineOpBotAction... actions) {
        int count = 0;
        for (MineOpBotAction action : actions) {
            if (register(action)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 注销指定名称的操作。
     *
     * @param name 操作名称
     * @return 注销成功返回 {@code true}
     */
    public static boolean unregister(String name) {
        return ACTIONS.remove(name) != null;
    }

    /**
     * 清空所有已注册的操作。
     */
    public static void clear() {
        ACTIONS.clear();
    }

    // ==================== 查询方法 ====================

    /**
     * 根据名称获取操作。
     *
     * @param name 操作名称
     * @return 操作实例，不存在返回 {@code null}
     */
    public static MineOpBotAction get(String name) {
        return ACTIONS.get(name);
    }

    /**
     * 检查指定名称的操作是否存在。
     *
     * @param name 操作名称
     * @return 存在返回 {@code true}
     */
    public static boolean exists(String name) {
        return ACTIONS.containsKey(name);
    }

    /**
     * 获取所有已注册的操作。
     *
     * @return 操作列表
     */
    public static List<MineOpBotAction> getAll() {
        return new ArrayList<>(ACTIONS.values());
    }

    /**
     * 获取所有操作名称。
     *
     * @return 操作名称集合
     */
    public static Set<String> getNames() {
        return new HashSet<>(ACTIONS.keySet());
    }

    /**
     * 根据类别获取操作列表。
     *
     * @param category 类别名称
     * @return 该类别下的所有操作
     */
    public static List<MineOpBotAction> getByCategory(String category) {
        return ACTIONS.values().stream()
                .filter(action -> action.getCategory().equals(category))
                .toList();
    }

    /**
     * 获取所有类别名称。
     *
     * @return 类别名称集合
     */
    public static Set<String> getCategories() {
        return ACTIONS.values().stream()
                .map(MineOpBotAction::getCategory)
                .collect(Collectors.toSet());
    }

    // ==================== 执行操作 ====================

    /**
     * 执行指定名称的操作。
     *
     * <p>执行流程：</p>
     * <ol>
     *   <li>检查操作是否存在</li>
     *   <li>检查玩家权限</li>
     *   <li>检查玩家是否在线（如需要）</li>
     *   <li>调用操作执行方法</li>
     * </ol>
     *
     * @param player   执行操作的玩家
     * @param name     操作名称
     * @param params   操作参数
     * @param callback 结果回调
     */
    public static void execute(ServerPlayerEntity player, String name, Map<String, Object> params, ActionCallback callback) {
        // 检查操作是否存在
        MineOpBotAction action = ACTIONS.get(name);
        if (action == null) {
            callback.onComplete(false, "操作不存在: " + name);
            return;
        }

        // 权限检查
        if (!action.hasPermission(player)) {
            callback.onComplete(false, "没有执行此操作的权限: " + name);
            return;
        }

        // 玩家检查
        if (action.requiresPlayer() && player == null) {
            callback.onComplete(false, "此操作需要玩家在线");
            return;
        }

        // 执行操作
        action.execute(player, params, callback);
    }

    /**
     * 执行操作（无参数）。
     *
     * @param player   执行操作的玩家
     * @param name     操作名称
     * @param callback 结果回调
     */
    public static void execute(ServerPlayerEntity player, String name, ActionCallback callback) {
        execute(player, name, Map.of(), callback);
    }

    // ==================== AI 交互功能 ====================

    /**
     * 获取操作描述信息（供 AI 理解）。
     *
     * @param name 操作名称
     * @return 描述信息字符串，不存在返回 null
     */
    public static String getActionDescription(String name) {
        MineOpBotAction action = get(name);
        if (action == null) {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("名称: ").append(action.getName()).append("\n");
        sb.append("描述: ").append(action.getDescription()).append("\n");
        sb.append("类别: ").append(action.getCategory()).append("\n");

        List<String> params = action.getParameters();
        if (!params.isEmpty()) {
            sb.append("参数:\n");
            for (String param : params) {
                sb.append("  - ").append(param).append("\n");
            }
        } else {
            sb.append("参数: 无\n");
        }

        return sb.toString();
    }

    /**
     * 获取所有操作的简要描述（供 AI 选择）。
     *
     * @return 操作描述列表
     */
    public static List<String> getAllActionDescriptions() {
        return ACTIONS.values().stream()
                .map(action -> String.format("- [%s] %s: %s",
                        action.getCategory(),
                        action.getName(),
                        action.getDescription().replace("\n", " ").trim()))
                .sorted()
                .toList();
    }

    /**
     * 获取所有操作信息（JSON 格式，供 AI 使用）。
     *
     * @return JSON 字符串
     */
    public static String getAllActionsInfo() {
        List<Map<String, Object>> actionInfos = ACTIONS.values().stream()
                .map(ActionManager::toActionInfo)
                .sorted(Comparator.comparing(a -> (String) a.get("name")))
                .toList();

        return GSON.toJson(Map.of(
                "total", ACTIONS.size(),
                "actions", actionInfos
        ));
    }

    /**
     * 将操作转换为信息 Map。
     *
     * @param action 操作实例
     * @return 信息 Map
     */
    private static Map<String, Object> toActionInfo(MineOpBotAction action) {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", action.getName());
        info.put("description", action.getDescription());
        info.put("category", action.getCategory());
        info.put("parameters", action.getParameters());
        info.put("requires_player", action.requiresPlayer());
        return info;
    }

    /**
     * 验证操作参数是否完整。
     *
     * @param name   操作名称
     * @param params 参数 Map
     * @return 验证结果，成功返回 null，失败返回错误消息
     */
    public static String validateParams(String name, Map<String, Object> params) {
        MineOpBotAction action = get(name);
        if (action == null) {
            return "操作不存在: " + name;
        }

        List<String> paramDefs = action.getParameters();
        if (paramDefs.isEmpty()) {
            return null;
        }

        // 检查参数是否为空
        if (params == null || params.isEmpty()) {
            return "缺少参数，需要: " + paramDefs;
        }

        return null;
    }

    // ==================== 统计功能 ====================

    /**
     * 获取已注册操作的总数。
     *
     * @return 操作总数
     */
    public static int size() {
        return ACTIONS.size();
    }

    /**
     * 检查是否没有任何已注册的操作。
     *
     * @return 为空返回 {@code true}
     */
    public static boolean isEmpty() {
        return ACTIONS.isEmpty();
    }

    /**
     * 获取各类别的操作数量统计。
     *
     * @return 类别 -> 数量的 Map
     */
    public static Map<String, Integer> getCategoryStats() {
        Map<String, Integer> stats = new HashMap<>();
        for (MineOpBotAction action : ACTIONS.values()) {
            stats.merge(action.getCategory(), 1, Integer::sum);
        }
        return stats;
    }

    /**
     * 获取统计信息字符串。
     *
     * @return 统计信息
     */
    public static String getStatsInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("已注册操作总数: ").append(size()).append("\n");

        Map<String, Integer> categoryStats = getCategoryStats();
        if (!categoryStats.isEmpty()) {
            sb.append("各类别统计:\n");
            categoryStats.forEach((category, count) ->
                    sb.append("  - ").append(category).append(": ").append(count).append("\n"));
        }

        return sb.toString();
    }

}