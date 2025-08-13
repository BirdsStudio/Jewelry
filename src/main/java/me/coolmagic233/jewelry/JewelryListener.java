package me.coolmagic233.jewelry;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.event.player.PlayerJoinEvent;
import cn.nukkit.event.player.PlayerQuitEvent;
import cn.nukkit.form.response.FormResponseSimple;
import org.sobadfish.playerjewerlycore.PlayerJewelryCore;

import java.util.List;

public class JewelryListener implements Listener {
    private Jewelry plugin;

    public JewelryListener(Jewelry plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e){
        Player player = e.getPlayer();
        Jewelry.proxy.join(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e){
        Player player = e.getPlayer();
        Jewelry.playerDressedJewelries.remove(player);
        Jewelry.playerJewelriesInventory.remove(player);
    }

    @EventHandler
    public void onFormResponse(PlayerFormRespondedEvent e){
        Player player = e.getPlayer();
        switch (e.getFormID()) {
            case Jewelry.FORM_ID_JEWELRY_MY -> {
                if (e.getResponse() instanceof FormResponseSimple responseSimple){
                    List<String> list = Jewelry.loadedJewelries.keySet().stream().toList();
                    String s = list.get(responseSimple.getClickedButtonId());
                    if (!Jewelry.playerJewelriesInventory.get(player).contains(s)){
                        player.sendMessage(plugin.getText("inventory_no").replace("@jewelry",s));
                        return;
                    }
                    if (Jewelry.playerDressedJewelries.get(player).contains(s)){
                        player.sendMessage(plugin.getText("disable").replace("@jewelry",s));
                        Jewelry.playerDressedJewelries.get(player).remove(s);
                        plugin.setJewelries(player,Jewelry.playerDressedJewelries.get(player));
                        return;
                    }
                    if (Jewelry.playerDressedJewelries.get(player).size() + 1 > Jewelry.JEWELRY_LIMIT){
                        player.sendMessage(plugin.getText("limit").replace("@jewelry",s));
                        return;
                    }
                    Jewelry.proxy.dressSingle(player,s);
                    List<String> playerDressedJewelries = Jewelry.playerDressedJewelries.get(player);
                    plugin.setJewelries(player,playerDressedJewelries);
                    player.sendMessage(plugin.getText("enable").replace("@jewelry",s));
                }
            }
            case Jewelry.FORM_ID_JEWELRY_SHOP -> {
                if (e.getResponse() instanceof FormResponseSimple responseSimple){
                    String jewelry = Jewelry.jewelryPrice.keySet().stream().toList().get(responseSimple.getClickedButtonId());
                    plugin.buy(player,jewelry);
                }
            }
        }
    }
}
