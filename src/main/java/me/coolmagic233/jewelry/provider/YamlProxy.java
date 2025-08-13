package me.coolmagic233.jewelry.provider;

import cn.nukkit.Player;
import cn.nukkit.utils.Config;
import me.coolmagic233.jewelry.Jewelry;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class YamlProxy implements IProxy {

    private Jewelry plugin;

    public YamlProxy(Jewelry plugin) {
        this.plugin = plugin;
    }

    @Override
    public void init(Jewelry plugin) {

    }

    @Override
    public void join(Player player) {
        plugin.executorService.execute(()->{
            Config data = new Config(plugin.getDataFolder() + File.separator + "data" + File.separator + player.getName() + ".yml", Config.YAML);
            List<String> inventory = data.getStringList("inventory");
            List<String> dressedJewelries = data.getStringList("dressed");
            ArrayList<String> timeoutList = new ArrayList<>();
            for (String s : inventory) {
                long time = data.getLong("time." + s);
                if (time == 0) continue;
                if (System.currentTimeMillis() >= time){
                    timeoutList.add(s);
                    data.remove("time." + s);
                }
            }
            for (String s : timeoutList) {
                inventory.remove(s);
                dressedJewelries.remove(s);
                player.sendMessage(plugin.getText("timeout").replace("@jewelry",s));
            }
            Jewelry.playerJewelriesInventory.put(player,inventory);
            Jewelry.playerDressedJewelries.put(player, dressedJewelries);
            data.set("inventory",inventory);
            data.set("dressed",dressedJewelries);
            data.save();
            plugin.setJewelries(player,Jewelry.playerDressedJewelries.get(player));
        });
    }

    @Override
    public void saveSingle(Player player, String jewelry, long timeout) {
        if (!Jewelry.playerJewelriesInventory.get(player).contains(jewelry)){
            Jewelry.playerJewelriesInventory.get(player).add(jewelry);
        }
        plugin.executorService.execute(()->{
            Config data = new Config(plugin.getDataFolder() + File.separator + "data" + File.separator + player.getName() + ".yml", Config.YAML);
            data.set("inventory",Jewelry.playerJewelriesInventory.get(player));
            data.set("time."+jewelry,timeout);
            data.save();
        });
    }

    @Override
    public void dressSingle(Player player, String jewelry) {
        if (Jewelry.playerDressedJewelries.get(player).contains(jewelry)) return;
        if (jewelry != null){
            Jewelry.playerDressedJewelries.get(player).add(jewelry);
        }
        plugin.executorService.execute(()->{
            Config data = new Config(plugin.getDataFolder() + File.separator + "data" + File.separator + player.getName() + ".yml", Config.YAML);
            data.set("dressed",jewelry != null ? Jewelry.playerDressedJewelries.get(player) : new ArrayList<>());
            data.save();
        });
    }

    @Override
    public void shutdown() {

    }
}
