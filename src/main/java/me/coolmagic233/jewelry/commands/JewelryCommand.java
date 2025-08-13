package me.coolmagic233.jewelry.commands;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.form.element.ElementButton;
import cn.nukkit.form.window.FormWindowSimple;
import me.coolmagic233.jewelry.Jewelry;

public class JewelryCommand extends Command {
    private Jewelry plugin;

    public JewelryCommand(String name,Jewelry plugin) {
        super(name);
        this.plugin = plugin;
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        if (args.length > 0){
            switch (args[0]){
                case "disable" -> {
                    if (sender instanceof Player player){
                        Jewelry.playerDressedJewelries.get(player).clear();
                        Jewelry.proxy.dressSingle(player,null);
                        plugin.setJewelries(player,null);
                    }
                }
                case "my" -> {
                    if (sender instanceof Player player){
                        FormWindowSimple form = new FormWindowSimple(plugin.getText("title_my"), "");
                        for (String s : Jewelry.loadedJewelries.keySet()) {
                            form.addButton(new ElementButton(plugin.getText("button").replace("@jewelry",s).replace("@status",plugin.getStatusString(player,s))));
                        }
                        player.showFormWindow(form,Jewelry.FORM_ID_JEWELRY_MY);
                    }
                }
                case "shop" -> {
                    if (sender instanceof Player player){
                        FormWindowSimple form = new FormWindowSimple(plugin.getText("title_shop"), "");
                        for (String s : Jewelry.loadedJewelries.keySet()) {
                            if (Jewelry.jewelryPrice.containsKey(s)){
                                form.addButton(new ElementButton(plugin.getText("button_shop").replace("@jewelry",s).replace("@price",String.valueOf(Jewelry.jewelryPrice.get(s)))));
                            }
                        }
                        player.showFormWindow(form,Jewelry.FORM_ID_JEWELRY_SHOP);
                    }
                }
                case "give" -> {
                    if (sender.isOp()){
                        if (args.length > 3){
                            Player player = plugin.getServer().getPlayer(args[1]);
                            if (player == null){
                                sender.sendMessage(plugin.getText("player_not_exists").replace("@player",args[1]));
                                return false;
                            }
                            String jewelry = args[2];
                            if (!Jewelry.loadedJewelries.containsKey(jewelry)){
                                sender.sendMessage(plugin.getText("jewelry_not_exists").replace("@player",args[1]).replace("@jewelry",jewelry));
                                return false;
                            }
                            if (args.length > 4) {
                                Jewelry.proxy.saveSingle(player,jewelry,0);
                                return false;
                            }
                            Jewelry.proxy.saveSingle(player,jewelry,System.currentTimeMillis() + Jewelry.SEVEN_DAYS_TIME);
                        }
                    }
                }
            }
        }
        return false;
    }
}
