package org.mineopbot.ai.action;

import java.util.function.Consumer;

/**
 * Action 执行回调接口。
 *
 * <p>简化的回调接口，用于异步接收操作执行结果。支持成功与失败两种状态，
 * 以及详细执行结果的回调。</p>
 *
 * <h2>使用示例</h2>
 * <pre>{@code
 * // 基本用法
 * action.execute(player, params, new ActionCallback() {
 *     @Override
 *     public void onComplete(boolean success, String message) {
 *         System.out.println(success ? "成功: " + message : "失败: " + message);
 *     }
 *
 *     @Override
 *     public void onDetail(String detail) {
 *         System.out.println("详细结果: " + detail);
 *     }
 * });
 *
 * // 使用工厂方法
 * ActionCallback callback = ActionCallback.of(
 *     msg -> System.out.println("成功: " + msg),
 *     msg -> System.err.println("失败: " + msg),
 *     detail -> System.out.println("详情: " + detail)
 * );
 * }</pre>
 *
 * @author PYmili
 * @version 3.0
 * @since 2.0
 */
public interface ActionCallback {

    /**
     * 操作完成时调用。
     *
     * <p>无论操作成功或失败，都会调用此方法。通过 success 参数区分结果状态。</p>
     *
     * @param success 是否成功执行
     * @param message 结果消息，描述执行结果或失败原因
     */
    void onComplete(boolean success, String message);

    /**
     * 操作详细结果回调。
     *
     * <p>当操作有详细执行结果时调用。例如命令执行的详细信息：
     * 命令内容、执行状态、返回值、执行者、位置、维度等。</p>
     *
     * <p>默认实现不执行任何操作，子类可重写以处理详细结果。</p>
     *
     * @param detail 详细结果信息
     */
    default void onDetail(String detail) {
        // 默认不处理详细结果
    }

    // ==================== 静态工厂方法 ====================

    /**
     * 创建一个简单的成功/失败回调。
     *
     * @param onSuccess 成功时的处理逻辑
     * @param onFailure 失败时的处理逻辑
     * @return 回调实例
     */
    static ActionCallback of(Consumer<String> onSuccess, Consumer<String> onFailure) {
        return new ActionCallback() {
            @Override
            public void onComplete(boolean success, String message) {
                if (success) {
                    onSuccess.accept(message);
                } else {
                    onFailure.accept(message);
                }
            }
        };
    }

    /**
     * 创建一个完整的回调，包含详细结果处理。
     *
     * @param onSuccess 成功时的处理逻辑
     * @param onFailure 失败时的处理逻辑
     * @param onDetail  详细结果处理逻辑
     * @return 回调实例
     */
    static ActionCallback of(Consumer<String> onSuccess, Consumer<String> onFailure, Consumer<String> onDetail) {
        return new ActionCallback() {
            @Override
            public void onComplete(boolean success, String message) {
                if (success) {
                    onSuccess.accept(message);
                } else {
                    onFailure.accept(message);
                }
            }

            @Override
            public void onDetail(String detail) {
                onDetail.accept(detail);
            }
        };
    }

    /**
     * 创建一个收集结果的回调。
     *
     * @param successes 成功消息收集列表
     * @param failures  失败消息收集列表
     * @return 回调实例
     */
    static ActionCallback collect(java.util.List<String> successes, java.util.List<String> failures) {
        return new ActionCallback() {
            @Override
            public void onComplete(boolean success, String message) {
                if (success) {
                    successes.add(message);
                } else {
                    failures.add(message);
                }
            }
        };
    }

    /**
     * 创建一个收集结果和详细信息的回调。
     *
     * @param successes 成功消息收集列表
     * @param failures  失败消息收集列表
     * @param details   详细结果收集列表
     * @return 回调实例
     */
    static ActionCallback collect(java.util.List<String> successes, java.util.List<String> failures,
                                  java.util.List<String> details) {
        return new ActionCallback() {
            @Override
            public void onComplete(boolean success, String message) {
                if (success) {
                    successes.add(message);
                } else {
                    failures.add(message);
                }
            }

            @Override
            public void onDetail(String detail) {
                details.add(detail);
            }
        };
    }

    /**
     * 创建一个空回调，忽略所有结果。
     *
     * @return 空回调实例
     */
    static ActionCallback empty() {
        return (success, message) -> {};
    }

    /**
     * 创建一个记录日志的回调。
     *
     * @param logger 日志记录器
     * @return 日志回调实例
     */
    static ActionCallback logging(org.slf4j.Logger logger) {
        return new ActionCallback() {
            @Override
            public void onComplete(boolean success, String message) {
                if (success) {
                    logger.info("[Action] 成功: {}", message);
                } else {
                    logger.warn("[Action] 失败: {}", message);
                }
            }

            @Override
            public void onDetail(String detail) {
                logger.info("[Action] 详情: {}", detail);
            }
        };
    }
}