package org.mineopbot.ai.chat;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;

import java.util.UUID;

/**
 * 用户信息消息实体类
 * 用于封装玩家实体信息，传递给AI进行分析
 */
public class UserInformationMessage {

    // ==================== 基础信息 ====================

    /**
     * 消息内容
     */
    private String message;

    /**
     * 玩家名称
     */
    private String playerName;

    /**
     * 玩家UUID
     */
    private UUID uuid;

    // ==================== 维度/世界信息 ====================

    /**
     * 当前维度ID (如 minecraft:overworld)
     */
    private Identifier dimension;

    // ==================== 位置信息 ====================

    /**
     * 精确坐标 (双精度浮点数)
     */
    private Vec3d pos;

    /**
     * 方块坐标 (整数)
     */
    private BlockPos blockPos;

    /**
     * 水平旋转角度 (视角方向)
     */
    private float yaw;

    /**
     * 垂直旋转角度 (俯仰角)
     */
    private float pitch;

    // ==================== 生命状态 ====================

    /**
     * 当前生命值
     */
    private float health;

    /**
     * 最大生命值
     */
    private float maxHealth;

    /**
     * 伤害吸收值 (金心)
     */
    private float absorptionAmount;

    /**
     * 是否存活
     */
    private boolean alive;

    // ==================== 饥饿与经验 ====================

    /**
     * 饥饿值 (0-20)
     */
    private int foodLevel;

    /**
     * 饱和度 (隐藏值，0-20)
     */
    private float saturationLevel;

    /**
     * 经验等级
     */
    private int experienceLevel;

    /**
     * 当前等级经验进度 (0.0-1.0)
     */
    private float experienceProgress;

    /**
     * 总经验值
     */
    private int totalExperience;

    // ==================== 游戏模式与能力 ====================

    /**
     * 游戏模式 (生存/创造/冒险/旁观)
     */
    private GameMode gameMode;

    /**
     * 是否允许飞行
     */
    private boolean allowFlying;

    /**
     * 是否正在飞行
     */
    private boolean flying;

    /**
     * 是否无敌
     */
    private boolean invulnerable;

    // ==================== 状态效果 ====================

    /**
     * 着火时间 (刻)
     */
    private int fireTicks;

    /**
     * 剩余空气值 (水下呼吸，-20为溺水伤害开始)
     */
    private int air;

    /**
     * 最大空气值 (通常为300刻，15秒)
     */
    private int maxAir;

    /**
     * 摔落距离
     */
    private float fallDistance;

    /**
     * 是否潜行
     */
    private boolean sneaking;

    /**
     * 是否疾跑
     */
    private boolean sprinting;

    /**
     * 是否游泳
     */
    private boolean swimming;

    // ==================== 装备信息 ====================

    /**
     * 主手物品名称
     */
    private String mainHandItem;

    /**
     * 副手物品名称
     */
    private String offHandItem;

    /**
     * 头盔物品名称
     */
    private String helmetItem;

    /**
     * 胸甲物品名称
     */
    private String chestplateItem;

    /**
     * 护腿物品名称
     */
    private String leggingsItem;

    /**
     * 靴子物品名称
     */
    private String bootsItem;

    // ==================== 其他信息 ====================

    /**
     * 当前选中快捷栏槽位 (0-8)
     */
    private int selectedSlot;

    /**
     * 从 ServerPlayerEntity 构建用户信息消息
     *
     * @param player  服务器玩家实体
     * @param message 玩家发送的消息内容
     * @return 构建完成的 UserInformationMessage 对象
     */
    public static UserInformationMessage fromPlayer(ServerPlayerEntity player, String message) {
        UserInformationMessage info = new UserInformationMessage();

        // 基础信息
        info.message = message;
        info.playerName = player.getName().getString();
        info.uuid = player.getUuid();

        // 维度信息
        ServerWorld world = player.getServerWorld();
        RegistryKey<World> dimensionKey = world.getRegistryKey();
        info.dimension = dimensionKey.getValue();

        // 位置信息
        info.pos = player.getPos();
        info.blockPos = player.getBlockPos();
        info.yaw = player.getYaw();
        info.pitch = player.getPitch();

        // 生命状态
        info.health = player.getHealth();
        info.maxHealth = player.getMaxHealth();
        info.absorptionAmount = player.getAbsorptionAmount();
        info.alive = player.isAlive();

        // 饥饿与经验
        info.foodLevel = player.getHungerManager().getFoodLevel();
        info.saturationLevel = player.getHungerManager().getSaturationLevel();
        info.experienceLevel = player.experienceLevel;
        info.experienceProgress = player.experienceProgress;
        info.totalExperience = player.totalExperience;

        // 游戏模式与能力
        info.gameMode = player.interactionManager.getGameMode();
        info.allowFlying = player.getAbilities().allowFlying;
        info.flying = player.getAbilities().flying;
        info.invulnerable = player.isInvulnerable();

        // 状态效果
        info.fireTicks = player.getFireTicks();
        info.air = player.getAir();
        info.maxAir = player.getMaxAir();
        info.fallDistance = player.fallDistance;
        info.sneaking = player.isSneaking();
        info.sprinting = player.isSprinting();
        info.swimming = player.isSwimming();

        // 装备信息
        ItemStack mainHand = player.getMainHandStack();
        info.mainHandItem = mainHand.isEmpty() ? "空" :mainHand.getName().getString();

        ItemStack offHand = player.getOffHandStack();
        info.offHandItem = offHand.isEmpty() ? "空" :offHand.getName().getString();

        ItemStack helmet = player.getEquippedStack(EquipmentSlot.HEAD);
        info.helmetItem = helmet.isEmpty() ? "空" :helmet.getName().getString();

        ItemStack chestplate = player.getEquippedStack(EquipmentSlot.CHEST);
        info.chestplateItem = chestplate.isEmpty() ? "空" :chestplate.getName().getString();

        ItemStack leggings = player.getEquippedStack(EquipmentSlot.LEGS);
        info.leggingsItem = leggings.isEmpty() ? "空" :leggings.getName().getString();

        ItemStack boots = player.getEquippedStack(EquipmentSlot.FEET);
        info.bootsItem = boots.isEmpty() ? "空" :boots.getName().getString();

        // 其他信息
        info.selectedSlot = player.getInventory().selectedSlot;

        return info;
    }

    /**
     * 生成格式化字符串，用于AI分析
     * 包含所有玩家状态信息，结构清晰易读
     *
     * @return 格式化后的玩家信息字符串
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(this.message);

        // 基础信息
        sb.append("\n玩家名称:").append(playerName);
        sb.append(";UUID:").append(uuid);

        // 维度位置
        sb.append(";维度:").append(dimension);
        sb.append(";精确坐标:").append(String.format("%.2f, %.2f, %.2f", pos.x, pos.y, pos.z));
        sb.append(";方块坐标:").append(blockPos.toShortString());
        sb.append(";视角方向:水平=").append(String.format("%.1f°", yaw))
                .append(", 俯仰=")
                .append(String.format("%.1f°", pitch));

        // 生命状态
        sb.append(";生命值:").append(String.format("%.1f/%.1f", health, maxHealth));
        if (absorptionAmount > 0) {
            sb.append("(+").append(String.format("%.1f", absorptionAmount)).append(" 吸收)");
        }
        sb.append(";状态:").append(alive ? "存活" :"死亡");

        // 饥饿经验
        sb.append(";饥饿值:").append(foodLevel).append("/20 (饱和度:")
                .append(String.format("%.1f", saturationLevel))
                .append(")");
        sb.append(";经验等级:").append(experienceLevel).append(" (进度:")
                .append(String.format("%.1f%%", experienceProgress * 100))
                .append(")");
        sb.append(";总经验值:").append(totalExperience);

        // 游戏模式
        sb.append(";当前模式:").append(gameMode.getName());
        sb.append(";飞行:").append(allowFlying ? "允许" :"禁止");
        if (allowFlying) {
            sb.append(flying ? " (正在飞行)" :" (未飞行)");
        }
        sb.append(";无敌状态:").append(invulnerable ? "是" :"否");

        // 状态效果
        if (fireTicks > 0) {
            sb.append(";着火:").append(fireTicks).append("刻");
        }
        sb.append(";空气值:").append(air).append("/").append(maxAir);
        if (air < 60) {
            sb.append("(即将窒息)");
        }
        if (fallDistance > 3) {
            sb.append(";摔落中:").append(String.format("%.1f米", fallDistance));
        }
        sb.append(";动作:");
        if (sneaking) sb.append("[潜行] ");
        if (sprinting) sb.append("[疾跑] ");
        if (swimming) sb.append("[游泳] ");
        if (!sneaking && !sprinting && !swimming) sb.append("[正常]");

        // 装备信息
        sb.append(";主手:").append(mainHandItem);
        sb.append(";副手:").append(offHandItem);
        sb.append(";盔甲:").append(helmetItem)
                .append("|").append(chestplateItem)
                .append("|").append(leggingsItem)
                .append("|").append(bootsItem);

        // 其他信息
        sb.append(";快捷栏槽位:").append(selectedSlot + 1).append("/9");

        return sb.toString();
    }
}