package org.cobra.moreores.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.cobra.moreores.MoreOresModInitializer;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    public static final KeyBinding SKILL_TREE_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.talents",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            KeyBinding.Category.create(MoreOresModInitializer.id("skills"))
    ));
    private ModKeyMappings() {}
    public static void register() {}
}
