package org.mineopbot.ai.config;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.mineopbot.MineOpBot;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * AI配置持久化存储类。
 *
 * <p>该类负责将{@link AiConfig}配置列表持久化到文件系统，
 * 提供配置的加载、保存、查询和管理功能。配置文件存储在
 * Fabric模组的配置目录下，以JSON格式保存。</p>
 *
 * <h2>配置文件位置</h2>
 * <p>配置文件保存在 {@code <游戏目录>/config/mineopbot_configs.json}</p>
 *
 * <h2>JSON格式示例</h2>
 * <pre>{@code
 * [
 *   {
 *     "name": "production",
 *     "apiKey": "sk-xxx",
 *     "baseUrl": "https://api.openai.com/v1",
 *     "modelName": "gpt-4"
 *   }
 * ]
 * }</pre>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * AiConfigStore store = new AiConfigStore();
 *
 * // 加载现有配置
 * List<AiConfig> configs = store.load();
 *
 * // 添加新配置（自动保存）
 * store.add(new AiConfig("name", "apiKey", "baseUrl", "modelName"));
 *
 * // 查找配置
 * AiConfig config = store.find("production");
 * }</pre>
 *
 * @author PYmili
 * @version 1.0
 * @since 1.0
 * @see AiConfig 配置数据类
 * @see AiConfigManager 配置管理器
 */
public class AiConfigStore {

    /**
     * JSON序列化/反序列化器。
     * 使用{@link GsonBuilder#setPrettyPrinting()}启用美化输出，便于人工阅读配置文件。
     */
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    /**
     * 配置列表的类型标记。
     * 用于GSON正确反序列化泛型列表类型 {@code List<AiConfig>}。
     * 由于Java的类型擦除，需要使用TypeToken保留泛型信息。
     */
    private static final Type CONFIG_LIST_TYPE =
            new TypeToken<List<AiConfig>>() {
            }.getType();

    /**
     * 配置文件名称。
     * 文件将保存在Fabric模组的配置目录下。
     */
    private static final String CONFIG_FILE_NAME = "mineopbot_configs.json";

    /**
     * 内存中的配置列表缓存。
     * 加载配置后缓存在此，后续操作直接修改此列表，
     * 需要{@link #save()}方法显式持久化。
     */
    private List<AiConfig> configs;

    /**
     * 获取配置文件对象。
     *
     * <p>配置文件位于Fabric的配置目录下，路径为：
     * {@code <游戏目录>/config/mineopbot_configs.json}</p>
     *
     * @return 配置文件的File对象，文件可能不存在
     */
    private File getConfigFile() {
        // 通过FabricLoader获取模组配置目录
        File file = FabricLoader.getInstance()
                .getConfigDir()
                .toFile();

        return new File(file, CONFIG_FILE_NAME);
    }

    /**
     * 从文件加载配置列表。
     *
     * <p>此方法会执行以下操作：</p>
     * <ol>
     *   <li>读取配置文件（如果存在）</li>
     *   <li>使用GSON反序列化JSON到{@code List<AiConfig>}</li>
     *   <li>将结果缓存到内存中</li>
     * </ol>
     *
     * <p>如果配置文件不存在或读取失败，将返回空列表并缓存。</p>
     *
     * @return 加载的配置列表，如果文件不存在或读取失败则返回空列表
     */
    public List<AiConfig> load() {
        File configFile = getConfigFile();

        // 检查配置文件是否存在
        if (!configFile.exists()) {
            MineOpBot.LOGGER.info("配置文件不存在，初始化空配置列表");
        }

        // 使用try-with-resources自动关闭文件读取器
        try (FileReader reader = new FileReader(configFile)) {
            // 反序列化JSON到配置列表
            List<AiConfig> loaded = GSON.fromJson(reader, CONFIG_LIST_TYPE);

            // 如果文件为空或格式错误，使用空列表
            this.configs = loaded != null ? loaded : new ArrayList<>();

            MineOpBot.LOGGER.info("成功加载 {} 个配置", this.configs.size());
        } catch (IOException e) {
            // 文件读取失败，使用空列表作为fallback
            MineOpBot.LOGGER.error("加载配置文件失败: {}", e.getMessage());
            this.configs = new ArrayList<>();
        }

        return this.configs;
    }

    /**
     * 将当前配置列表保存到文件。
     *
     * <p>将内存中的配置列表序列化为JSON并写入文件。
     * 调用此方法会覆盖现有文件内容。</p>
     *
     * @return 保存成功返回{@code true}，保存失败返回{@code false}
     */
    public boolean save() {
        File configFile = getConfigFile();

        // 使用try-with-resources自动关闭文件写入器
        try (FileWriter writer = new FileWriter(configFile)) {
            // 序列化配置列表到JSON文件
            GSON.toJson(configs, writer);

            MineOpBot.LOGGER.info("配置已保存到文件");
            return true;
        } catch (IOException e) {
            MineOpBot.LOGGER.error("保存配置文件失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 添加或更新配置。
     *
     * <p>如果已存在同名配置，将先移除旧配置再添加新配置（覆盖行为）。
     * 添加后会自动调用{@link #save()}持久化到文件。</p>
     *
     * @param config 要添加的配置，不能为null
     * @return 添加成功返回{@code true}，保存失败返回{@code false}
     */
    public boolean add(AiConfig config) {
        // 移除同名旧配置，实现覆盖语义
        configs.removeIf(c -> c.getName().equals(config.getName()));

        // 添加新配置
        configs.add(config);

        // 持久化到文件
        if (!save()) {
            MineOpBot.LOGGER.error("已添加/更新配置: {}", config.getName());
            return false;
        }

        MineOpBot.LOGGER.info("已添加/更新配置: {}", config.getName());
        return true;
    }

    /**
     * 移除指定名称的配置。
     *
     * <p>如果配置存在且被移除，将自动保存更改到文件。</p>
     *
     * @param name 要移除的配置名称
     * @return 移除成功返回{@code true}，配置不存在返回{@code false}
     */
    public boolean remove(String name) {
        // 从列表中移除匹配名称的配置
        boolean removed = configs.removeIf(c -> c.getName().equals(name));

        // 只有实际移除了配置才保存
        if (removed) {
            save();
        }

        MineOpBot.LOGGER.info("已删除配置: {}", name);
        return removed;
    }

    /**
     * 查找指定名称的配置。
     *
     * <p>在配置列表中进行线性搜索，返回第一个匹配的配置。</p>
     *
     * @param name 要查找的配置名称
     * @return 找到的配置实例，如果不存在则返回{@code null}
     */
    public AiConfig find(String name) {
        return configs.stream()
                .filter(c -> c.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    /**
     * 检查指定名称的配置是否存在。
     *
     * @param name 要检查的配置名称
     * @return 配置存在返回{@code true}，否则返回{@code false}
     */
    public boolean exists(String name) {
        return configs.stream().anyMatch(c -> c.getName().equals(name));
    }

    /**
     * 获取所有配置的副本列表。
     *
     * <p>返回配置列表的防御性副本，修改返回的列表不会影响内部状态。
     * 如果需要修改配置，请使用{@link #add(AiConfig)}或{@link #remove(String)}方法。</p>
     *
     * @return 配置列表的副本，如果未加载过配置则返回空列表
     */
    public List<AiConfig> getAll() {
        // 返回防御性副本，防止外部直接修改内部状态
        return new ArrayList<>(configs);
    }

}