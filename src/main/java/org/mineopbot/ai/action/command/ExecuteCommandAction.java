package org.mineopbot.ai.action.command;

import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.mineopbot.MineOpBot;
import org.mineopbot.ai.action.ActionCallback;
import org.mineopbot.ai.action.MineOpBotAction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 执行 Minecraft 命令的操作。
 *
 * <p>允许 AI 执行 Minecraft 原生命令，如游戏模式切换、传送、给予物品等。
 * 通过自定义 {@link CommandOutput} 捕获命令的实际文本输出。</p>
 *
 * <h2>输出捕获原理</h2>
 * <p>使用 {@link ServerCommandSource#withOutput(CommandOutput)} 创建自定义命令源，
 * 拦截所有命令输出消息，获取命令执行的真正结果文本。</p>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 传送命令
 * {"name": "command_execute", "params": {"command": "/tp @p 100 64 200"}}
 *
 * // 查找村庄
 * {"name": "command_execute", "params": {"command": "/locate village"}}
 *
 * // 给予物品
 * {"name": "command_execute", "params": {"command": "/give @p diamond 64"}}
 * }</pre>
 *
 * @author PYmili
 * @version 3.0
 * @since 1.0
 */
public class ExecuteCommandAction implements MineOpBotAction {

    /** 操作名称常量 */
    private static final String NAME = "command_execute";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return """
    ```
    # 功能
    执行Minecraft原生命令，如传送、给予物品、游戏模式切换等

    # 示例
    {"name": "command_execute", "params": {"command": "/tp @p 100 64 200"}}
    ```
    """;
    }

    @Override
    public List<String> getParameters() {
        return List.of("command: 要执行的Minecraft命令（可带或不带斜杠前缀）");
    }

    /**
     * 执行命令操作。
     *
     * <p>处理流程：</p>
     * <ol>
     *   <li>从参数中提取命令字符串</li>
     *   <li>创建带输出捕获的命令源</li>
     *   <li>解析并执行命令</li>
     *   <li>通过回调返回执行结果和输出</li>
     * </ol>
     *
     * @param player   执行操作的玩家
     * @param params   操作参数，包含 "command" 键
     * @param callback 结果回调
     */
    @Override
    public void execute(ServerPlayerEntity player, Map<String, Object> params, ActionCallback callback) {
        // 获取并验证命令
        String command = getCommand(params);
        if (command == null) {
            callback.onComplete(false, "缺少参数: command");
            return;
        }

        // 创建输出捕获器并执行命令
        List<String> outputs = new ArrayList<>();
        try {
            // 创建带输出捕获的命令源
            ServerCommandSource source = createSource(player, outputs);

            // 获取命令管理器
            CommandManager manager = Objects.requireNonNull(player.getServer()).getCommandManager();

            // 解析并执行命令
            ParseResults<ServerCommandSource> parsed = manager.getDispatcher().parse(command, source);
            int result = manager.getDispatcher().execute(parsed);

            // 返回捕获的输出（纯文本，不封装）
            if (!outputs.isEmpty()) {
                callback.onDetail(String.join("; ", outputs));
            }

            // 返回执行状态
            boolean success = result > 0;
            callback.onComplete(success, success ? "成功" : "失败");

        } catch (CommandSyntaxException e) {
            // 命令语法错误
            callback.onDetail("语法错误: " + e.getMessage());
            callback.onComplete(false, "语法错误");

        } catch (Exception e) {
            // 其他执行异常
            MineOpBot.LOGGER.error("[{}] 执行异常", NAME, e);
            callback.onDetail("异常: " + e.getMessage());
            callback.onComplete(false, "执行异常");
        }
    }

    @Override
    public String getCategory() {
        return "command";
    }

    // ==================== 私有方法 ====================

    /**
     * 从参数中提取并标准化命令字符串。
     *
     * <p>处理步骤：</p>
     * <ul>
     *   <li>获取 "command" 参数值</li>
     *   <li>去除首尾空白</li>
     *   <li>移除开头的斜杠（如有）</li>
     * </ul>
     *
     * @param params 参数 Map
     * @return 标准化后的命令字符串，无效时返回 null
     */
    private String getCommand(Map<String, Object> params) {
        Object cmd = params.get("command");
        if (cmd == null) {
            return null;
        }

        String command = cmd.toString().trim();
        if (command.isEmpty()) {
            return null;
        }

        // Brigadier 不需要斜杠前缀
        return command.startsWith("/") ? command.substring(1) : command;
    }

    /**
     * 创建带输出捕获的命令源。
     *
     * <p>使用匿名类实现 {@link CommandOutput} 接口，将所有命令输出
     * 捕获到指定的列表中，供后续返回给 AI。</p>
     *
     * @param player  玩家
     * @param outputs 用于存储捕获输出的列表
     * @return 配置了输出捕获的命令源
     */
    private ServerCommandSource createSource(ServerPlayerEntity player, List<String> outputs) {
        return player.getCommandSource().withOutput(new CommandOutput() {

            /**
             * 捕获命令输出消息。
             */
            @Override
            public void sendMessage(Text message) {
                String text = message.getString();
                if (!text.isEmpty()) {
                    outputs.add(text);
                }
            }

            /**
             * 允许接收命令反馈。
             */
            @Override
            public boolean shouldReceiveFeedback() {
                return true;
            }

            /**
             * 允许追踪命令输出。
             */
            @Override
            public boolean shouldTrackOutput() {
                return true;
            }

            /**
             * 不广播给其他管理员。
             */
            @Override
            public boolean shouldBroadcastConsoleToOps() {
                return false;
            }
        });
    }
}