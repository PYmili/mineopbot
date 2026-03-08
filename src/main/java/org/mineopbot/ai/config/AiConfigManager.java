package org.mineopbot.ai.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.jetbrains.annotations.NotNull;
import org.mineopbot.MineOpBot;

/**
 * AI配置管理器。
 *
 * <p>该类负责管理当前激活的AI配置和对应的LangChain4J模型实例。
 * 提供配置的切换、添加、删除等操作，是AI配置系统的主要入口点。</p>
 *
 * <h2>主要职责</h2>
 * <ul>
 *   <li>管理当前激活的AI配置 ({@link AiConfig})</li>
 *   <li>创建和维护对应的LangChain4J聊天模型实例 ({@link OpenAiChatModel})</li>
 *   <li>通过{@link AiConfigStore}持久化配置数据</li>
 * </ul>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * AiConfigStore store = new AiConfigStore();
 * store.load();
 * AiConfigManager manager = new AiConfigManager(store);
 *
 * // 切换到指定配置
 * AiConfig config = store.find("production");
 * manager.switchConfig(config);
 *
 * // 获取模型进行对话
 * OpenAiChatModel model = manager.getModel();
 * }</pre>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 * @see AiConfig 配置数据类
 * @see AiConfigStore 配置持久化存储
 */
public class AiConfigManager {

    /**
     * 当前激活的AI配置。
     * 通过{@link #switchConfig(AiConfig)}方法设置。
     */
    private AiConfig config;

    /**
     * 基于当前配置创建的LangChain4J聊天模型实例。
     * 在切换配置时会自动重建此实例。
     */
    private OpenAiStreamingChatModel model;

    /**
     * 配置存储实例，用于持久化和检索配置数据。
     * 通过构造函数注入，支持外部管理存储生命周期。
     */
    private final AiConfigStore store;

    /**
     * 构造一个AiConfigManager实例。
     *
     * <p>需要传入已初始化的{@link AiConfigStore}实例，
     * 建议先调用{@link AiConfigStore#load()}加载现有配置。</p>
     *
     * @param store 配置存储实例，用于读取和保存配置，不能为null
     */
    public AiConfigManager(AiConfigStore store) {
        this.store = store;
    }

    /**
     * 切换到指定的AI配置。
     *
     * <p>此方法会执行以下操作：</p>
     * <ol>
     *   <li>更新当前配置引用</li>
     *   <li>基于新配置创建新的{@link OpenAiChatModel}实例</li>
     *   <li>记录切换日志</li>
     * </ol>
     *
     * <p>切换成功后，后续的AI对话将使用新配置的模型。</p>
     *
     * @param config 要切换的目标配置，不能为null
     * @return 切换成功返回{@code true}，切换失败返回{@code false}
     */
    public boolean switchConfig(@NotNull AiConfig config) {
        try {
            // 更新当前配置引用
            this.config = config;

            // 基于配置构建LangChain4J OpenAI兼容的聊天模型
            // 支持所有兼容OpenAI API的服务端点
            this.model = OpenAiStreamingChatModel.builder()
                    .apiKey(config.getApiKey())
                    .baseUrl(config.getBaseUrl())
                    .modelName(config.getModelName())
                    .build();

            MineOpBot.LOGGER.info("切换模型配置：{}", config.getName());
            return true;
        } catch (Exception e) {
            // 模型构建失败，可能是配置参数无效
            MineOpBot.LOGGER.error("切换模型配置{}失败！", config.getName());
            return false;
        }
    }

    /**
     * 通过配置名称切换到指定配置。
     *
     * <p>这是一个便捷方法，内部会从存储中查找对应名称的配置，
     * 然后调用{@link #switchConfig(AiConfig)}进行切换。</p>
     *
     * @param configName 要切换的配置名称，不能为null
     * @return 切换成功返回{@code true}，配置不存在或切换失败返回{@code false}
     * @see #switchConfig(AiConfig)
     */
    public boolean switchConfig(@NotNull String configName) {
        // 从存储中查找指定名称的配置
        AiConfig aiConfig = store.find(configName);

        if (aiConfig == null) {
            MineOpBot.LOGGER.warn("配置不存在: {}", configName);
            return false;
        }

        return switchConfig(aiConfig);
    }

    /**
     * 添加新的AI配置。
     *
     * <p>将新配置添加到存储中。如果已存在同名配置，添加操作将失败
     * 并记录警告日志。此方法不会自动切换到新添加的配置。</p>
     *
     * @param config 要添加的配置，不能为null
     * @return 添加成功返回{@code true}，配置已存在或保存失败返回{@code false}
     */
    public boolean addConfig(@NotNull AiConfig config) {
        // 检查是否已存在同名配置，防止意外覆盖
        if (store.find(config.getName()) != null) {
            MineOpBot.LOGGER.warn("配置已存在: {}", config.getName());
            return false;
        }

        return store.add(config);
    }

    /**
     * 删除指定名称的配置。
     *
     * <p>从存储中移除配置。如果当前正在使用被删除的配置，
     * 需要手动切换到其他配置，否则{@link #getConfig()}和{@link #getModel()}
     * 仍会返回旧的实例。</p>
     *
     * @param configName 要删除的配置名称，不能为null
     * @return 删除成功返回{@code true}，配置不存在返回{@code false}
     */
    public boolean removeConfig(@NotNull String configName) {
        return store.remove(configName);
    }

    /**
     * 获取当前激活的AI配置。
     *
     * @return 当前配置实例，如果尚未切换任何配置则返回{@code null}
     */
    public AiConfig getConfig() {
        return config;
    }

    /**
     * 获取当前激活的LangChain4J聊天模型实例。
     *
     * <p>此模型实例基于当前配置创建，可直接用于AI对话。
     * 每次调用{@link #switchConfig(AiConfig)}时都会重建此实例。</p>
     *
     * @return 当前的聊天模型实例，如果尚未切换任何配置则返回{@code null}
     */
    public OpenAiStreamingChatModel getModel() {
        return model;
    }

    /**
     * 获取当前AI管理实例的{@link AiConfigStore}实例。
     *
     * @return {@link AiConfigStore}
     */
    public AiConfigStore getStore() {
        return store;
    }

}