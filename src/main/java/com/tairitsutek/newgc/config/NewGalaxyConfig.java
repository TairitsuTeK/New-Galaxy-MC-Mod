package com.tairitsutek.newgc.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class NewGalaxyConfig {

    public static final ModConfigSpec SPEC;
    public static final Client CLIENT;

    static {
        Pair<Client, ModConfigSpec> clientPair =
                new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = clientPair.getLeft();
        SPEC = clientPair.getRight();
    }

    public static class Client {
        public final ModConfigSpec.BooleanValue debugMode;
        public final ModConfigSpec.BooleanValue shaderCompatibleSky;
        public final ModConfigSpec.BooleanValue airlessBlackSky;

        public Client(ModConfigSpec.Builder builder) {
            builder.comment("调试设置").push("debug");
            debugMode = builder
                    .comment("开启后，在星球 HUD 下方显示调试按钮，可直接切换环境状态")
                    .define("debugMode", false);
            builder.pop();

            builder.comment("光影兼容设置").push("compat");
            shaderCompatibleSky = builder
                    .comment("检测到 Iris/Oculus 光影时，把星球天空交给光影渲染，并使用生物群系的天空色。",
                            "关闭后强制使用模组自带天空，可能与光影的天空、日月和雾产生冲突。")
                    .define("shaderCompatibleSky", true);
            airlessBlackSky = builder
                    .comment("无大气天体在光影模式下保留光影地形着色和阴影，但清空光影天空/云层/大气雾：",
                            "由模组绘制黑底星空、行星贴图和白色太阳。需要光影包提供无大气白光的 world2 类别；",
                            "配套的 Complementary Unbound 修改版说明见 README 的光影兼容一节。",
                            "大气天体（金星、火星、木星、土星、天王星、海王星、土卫六）不受影响；其余天体按无大气处理。")
                    .define("airlessBlackSky", true);
            builder.pop();
        }
    }
}