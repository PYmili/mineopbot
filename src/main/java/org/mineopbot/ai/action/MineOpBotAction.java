package org.mineopbot.ai.action;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;
import java.util.Map;

/**
 * AI 操作 Minecraft 的基础接口。
 *
 * <p>所有 AI 可执行的操作都需要实现此接口。该接口定义了操作的基本信息
 * （名称、描述、参数）和执行方法。</p>
 *
 * <h2>功能规范</h2>
 * <ul>
 *   <li>操作名称 - 唯一标识操作，使用 snake_case 命名风格</li>
 *   <li>操作描述 - 向 AI 解释操作用途，用于 AI 理解和选择操作</li>
 *   <li>参数列表 - 描述操作需要的参数</li>
 *   <li>执行方法 - 实现具体的操作逻辑，通过回调返回结果</li>
 * </ul>
 *
 * <h2>命名规范</h2>
 * <p>操作名称格式：{@code <类别>_<动作>}</p>
 * <ul>
 *   <li>使用小写字母和下划线</li>
 *   <li>示例：{@code block_place}, {@code item_give}, {@code entity_spawn}</li>
 * </ul>
 *
 * <h2>实现示例</h2>
 * <pre>{@code
 * public class PlaceBlockAction implements MineOpBotAction {
 *
 *     @Override
 *     public String getName() {
 *         return "block_place";
 *     }
 *
 *     @Override
 *     public String getDescription() {
 *         return "在指定位置放置方块";
 *     }
 *
 *     @Override
 *     public List<String> getParameters() {
 *         return List.of("position: 位置坐标(x,y,z)", "block_id: 方块ID");
 *     }
 *
 *     @Override
 *     public void execute(ServerPlayerEntity player, Map<String, Object> params, ActionCallback callback) {
 *         // 实现放置方块的逻辑
 *         callback.onComplete(true, "方块已放置");
 *     }
 * }
 * }</pre>
 *
 * @author PYmili
 * @version 3.0
 * @since 1.0
 */
public interface MineOpBotAction {

    /**
     * 获取操作的唯一名称。
     *
     * <p>名称用于 AI 识别和调用操作，需要在所有操作中保持唯一。</p>
     *
     * @return 操作名称
     */
    String getName();

    /**
     * 获取操作的描述信息。
     *
     * <p>描述信息用于向 AI 解释操作的用途和行为。
     * 应该简洁明了，说明操作的功能、适用场景和注意事项。</p>
     *
     * @return 操作描述
     */
    String getDescription();

    /**
     * 获取参数列表。
     *
     * <p>返回操作需要的参数描述列表。每个元素格式为 {@code "参数名: 描述"}。
     * 返回空列表表示操作不需要参数。</p>
     *
     * @return 参数描述列表
     */
    default List<String> getParameters() {
        return List.of();
    }

    /**
     * 执行操作。
     *
     * <p>实现具体的操作逻辑。该方法会被 AI 调用时触发，
     * 需要处理参数验证、权限检查和错误处理。</p>
     *
     * <p>执行结果通过回调返回：</p>
     * <ul>
     *   <li>成功：调用 {@code callback.onComplete(true, message)}</li>
     *   <li>失败：调用 {@code callback.onComplete(false, message)}</li>
     * </ul>
     *
     * @param player   执行操作的玩家
     * @param params   操作参数
     * @param callback 结果回调
     */
    void execute(ServerPlayerEntity player, Map<String, Object> params, ActionCallback callback);

    /**
     * 检查玩家是否有权限执行此操作。
     *
     * <p>默认实现允许所有玩家执行。
     * 可以重写此方法实现自定义权限控制。</p>
     *
     * @param player 要检查的玩家
     * @return 有权限返回 {@code true}
     */
    default boolean hasPermission(ServerPlayerEntity player) {
        return true;
    }

    /**
     * 获取操作所属的类别。
     *
     * <p>类别用于组织和筛选操作。默认返回 "general"。</p>
     *
     * @return 操作类别
     */
    default String getCategory() {
        return "general";
    }

    /**
     * 判断操作是否需要玩家在线执行。
     *
     * <p>某些操作可能不需要玩家在线（如服务器管理操作）。
     * 默认返回 {@code true}。</p>
     *
     * @return 需要玩家在线返回 {@code true}
     */
    default boolean requiresPlayer() {
        return true;
    }

}