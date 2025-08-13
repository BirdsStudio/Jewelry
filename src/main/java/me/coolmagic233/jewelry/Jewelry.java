package me.coolmagic233.jewelry;

import cn.nukkit.Player;
import cn.nukkit.plugin.PluginBase;
import me.coolmagic233.jewelry.commands.JewelryCommand;
import me.coolmagic233.jewelry.provider.IProxy;
import me.coolmagic233.jewelry.provider.MysqlProxy;
import me.coolmagic233.jewelry.provider.YamlProxy;
import me.onebone.economyapi.EconomyAPI;
import org.sobadfish.playerjewerlycore.PlayerJewelryCore;
import org.sobadfish.playerjewerlycore.core.GeometryData;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Jewelry extends PluginBase {
    public static IProxy proxy;
    public static final int FORM_ID_JEWELRY_MY = 2025081201;
    public static final int FORM_ID_JEWELRY_SHOP = 2025081202;
    public static final int JEWELRY_LIMIT = 2;
    public static final long SEVEN_DAYS_TIME = 604800000;
    public static Map<String, Integer> jewelryPrice = new HashMap<>();
    public ExecutorService executorService = Executors.newSingleThreadExecutor();
    public static Map<String, GeometryData> loadedJewelries = new HashMap<>();
    public static Map<Player, List<String>> playerJewelriesInventory = new HashMap<>();
    public static Map<Player, List<String>> playerDressedJewelries = new HashMap<>();
    @Override
    public void onEnable() {
        saveDefaultConfig();
        File jewelriesFileFolder = new File(getDataFolder() + File.separator + "jewelries");
        if (!jewelriesFileFolder.exists()) jewelriesFileFolder.mkdirs();

        for (File file : jewelriesFileFolder.listFiles()) {
            if (file.isDirectory()){
                File image = new File(file.getPath() + File.separator + "jewelry.png");
                File model = new File(file.getPath() + File.separator + "jewelry.json");
                loadedJewelries.put(file.getName(),PlayerJewelryCore.getInstance().loadFileToGeometryData(image,model));
                if (getConfig().exists("price."+file.getName())){
                    jewelryPrice.put(file.getName(),getConfig().getInt("price."+file.getName()));
                }
                if (loadedJewelries.get(file.getName()) != null){
                    getLogger().info("加载饰品: " + file.getName());
                }
            }
        }

        if (getConfig().getString("provider").equals("mysql")){
            proxy = new MysqlProxy();
        }else {
            proxy = new YamlProxy(this);
        }

        proxy.init(this);

        getServer().getPluginManager().registerEvents(new JewelryListener(this),this);

        getServer().getCommandMap().register("",new JewelryCommand("jewelry",this));
    }

    public void buy(Player player,String jewelry){
        if (playerJewelriesInventory.get(player).contains(jewelry)){
            player.sendMessage(getText("already_buy").replace("@jewelry",jewelry));
            return;
        }
        if (!jewelryPrice.containsKey(jewelry)){
            player.sendMessage(getText("cannot_buy").replace("@jewelry",jewelry));
            return;
        }
        int price = jewelryPrice.get(jewelry);
        if (EconomyAPI.getInstance().myMoney(player) < price){
            player.sendMessage(getText("not_enough").replace("@jewelry",jewelry));
            return;
        }
        EconomyAPI.getInstance().reduceMoney(player,price);
        proxy.saveSingle(player,jewelry,System.currentTimeMillis() + SEVEN_DAYS_TIME);
        player.sendMessage(getText("buy_successful").replace("@jewelry",jewelry));
    }

    public String getText(String key){
        return getConfig().getString("text."+key);
    }

    public void setJewelries(Player player,List<String> jewelries){
        PlayerJewelryCore instance = PlayerJewelryCore.getInstance();
        instance.PLAYERS.clear();
        if (jewelries == null){
            instance.updatePlayerSkinModel(player);
            return;
        }

        for (String jewelry : jewelries) {
            instance.addPlayerGeometryData(jewelry,loadedJewelries.get(jewelry));
        }

        instance.updatePlayerSkinModel(player);
    }

    public String getStatusString(Player player,String jewelry){
        if (playerJewelriesInventory.get(player) != null){
            if (playerJewelriesInventory.get(player).contains(jewelry)){
                boolean status = playerDressedJewelries.get(player).contains(jewelry);
                if (status){
                    return getText("status_dressed");
                } else {
                    return getText("status_yes");
                }
            }
        }
        return getText("status_no");
    }


}