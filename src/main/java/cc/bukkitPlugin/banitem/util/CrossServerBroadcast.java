package cc.bukkitPlugin.banitem.util;

import java.lang.reflect.Method;

import org.bukkit.Bukkit;

/**
 * 把本服播报同步到其它子服。
 *
 * <p>Crucible 混合端里插件与模组同进程，但类加载器隔离，插件不能直接引用模组类。
 * 这里用反射调用 AEMobileChat 的 {@code bridge.BroadcastBridge.publish(String)}：
 * 模组没装、版本过旧或调用失败时只记一次日志，本地播报照常。
 *
 * <p>播报内容是纯文本，接收端会去掉颜色码并统一灰化，因此这里不需要处理样式。
 */
public final class CrossServerBroadcast {

    /** 新包名优先；旧包名仅用于旧版 HorizonChat 回退。 */
    private static final String[] TARGETS = new String[] {
            "dev.dsmnh.horizon.chat.bridge.BroadcastBridge",
            "com.huaxidesu.gtnchat.bridge.BroadcastBridge"
    };
    private static final String METHOD = "publish";

    private static Method method;
    private static boolean resolved;
    private static boolean warned;

    private CrossServerBroadcast() {}

    /**
     * 转发一条公开播报。
     *
     * @param text 纯文本，可含 {@code &} 颜色码
     */
    public static void publish(String text) {
        if (text == null || text.isEmpty()) return;
        Method m = resolve();
        if (m == null) return;
        try {
            m.invoke(null, text);
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Bukkit.getLogger().warning("[BanItem] 跨服播报失败（不影响本服播报）：" + t);
            }
        }
    }

    private static synchronized Method resolve() {
        if (resolved) return method;
        resolved = true;
        for (String sTarget : TARGETS) {
            try {
                Class<?> bridge = Class.forName(sTarget);
                method = bridge.getMethod(METHOD, String.class);
                if (method != null) break;
            } catch (Throwable t) {
                // 尝试下一个类名；都不可用时静默降级，本地播报不受影响
                method = null;
            }
        }
        return method;
    }
}