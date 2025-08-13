package me.coolmagic233.jewelry.provider;

import cn.nukkit.Player;
import me.coolmagic233.jewelry.Jewelry;

public interface IProxy {
    void init(Jewelry plugin);
    void join(Player player);
    void saveSingle(Player player,String jewelry,long timeout);
    void dressSingle(Player player,String jewelry);
    void shutdown();
}
