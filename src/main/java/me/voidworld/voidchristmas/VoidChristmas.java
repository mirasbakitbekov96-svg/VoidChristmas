package me.voidworld.voidchristmas;

import org.bukkit.plugin.java.JavaPlugin;

public class VoidChristmas extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("VoidChristmas запущен!");
    }

    @Override
    public void onDisable() {
        getLogger().info("VoidChristmas выключен!");
    }
}
