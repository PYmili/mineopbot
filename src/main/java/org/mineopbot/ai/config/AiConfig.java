package org.mineopbot.ai.config;

/**
 * AI模型配置数据类。
 *
 * <p>该类用于存储AI模型连接所需的各种配置参数，包括API密钥、
 * 基础URL和模型名称。每个配置实例代表一个独立的AI服务端点配置。</p>
 *
 * <p>配置支持多个不同的AI服务提供商，通过baseUrl字段可以连接到
 * 兼容OpenAI API的各种服务（如OpenAI、Azure OpenAI、本地部署的模型等）。</p>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 */
public class AiConfig {

    /**
     * 配置名称，用于唯一标识此配置。
     * 在配置列表中作为主键使用，添加新配置时会覆盖同名配置。
     */
    private String name;

    /**
     * API密钥，用于身份验证。
     * 在调用AI服务API时作为Authorization头部的Bearer Token使用。
     */
    private String apiKey;

    /**
     * API基础URL地址。
     * 指定AI服务的端点地址，如 <a href="https://api.openai.com/v1">api.openai</a> 或自定义部署地址。
     */
    private String baseUrl;

    /**
     * 模型名称/标识符。
     * 指定要使用的具体模型，如 gpt-4、gpt-3.5-turbo 等。
     */
    private String modelName;

    public AiConfig() {}

    /**
     * 构造一个AiConfig实例。
     *
     * <p>创建新的AI配置对象，包含连接AI服务所需的必要参数。
     * name字段需要通过{@link #setName(String)}方法单独设置。</p>
     *
     * @param apiKey   API密钥，用于服务端身份验证，不能为null或空
     * @param baseUrl  AI服务的API基础URL，如 <a href="https://api.openai.com/v1">api.openai</a>
     * @param modelName 要使用的模型名称，如 "gpt-4"、"gpt-3.5-turbo"
     */
    public AiConfig(String name, String apiKey, String baseUrl, String modelName) {
        this.name = name;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.modelName = modelName;
    }

    /**
     * 获取配置名称。
     *
     * @return 配置的唯一标识名称，如果未设置可能返回null
     */
    public String getName() {
        return name;
    }

    /**
     * 设置配置名称。
     *
     * <p>名称用于在配置列表中唯一标识此配置，设置时需确保不与
     * 其他配置重名，否则在存储时会被覆盖。</p>
     *
     * @param name 配置名称，建议使用有意义的标识符如 "production"、"dev"
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取API密钥。
     *
     * @return API密钥字符串
     */
    public String getApiKey() {
        return apiKey;
    }

    /**
     * 设置API密钥。
     *
     * <p>API密钥是敏感信息，设置时需注意安全，避免在日志或错误消息中泄露。</p>
     *
     * @param apiKey 新的API密钥
     */
    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * 获取API基础URL。
     *
     * @return API基础URL地址
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * 设置API基础URL。
     *
     * <p>通过修改此值可以切换不同的AI服务提供商或自定义部署端点。</p>
     *
     * @param baseUrl 新的API基础URL
     */
    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * 获取模型名称。
     *
     * @return 当前配置的模型名称
     */
    public String getModelName() {
        return modelName;
    }

    /**
     * 设置模型名称。
     *
     * <p>模型名称需要与目标API服务支持的模型列表匹配，
     * 否则在调用时可能会返回错误。</p>
     *
     * @param modelName 新的模型名称
     */
    public void setModelName(String modelName) {
        this.modelName = modelName;
    }
}