package me.coolmagic233.jewelry.provider;

import cn.nukkit.Player;
import cn.nukkit.utils.Config;
import me.coolmagic233.jewelry.Jewelry;

import java.io.File;
import java.sql.*;
import java.util.*;

public class MysqlProxy implements IProxy{
    public static Connection connection;
    private Jewelry plugin;

    @Override
    public void shutdown() {
        try {
            connection.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void init(Jewelry plugin) {
        this.plugin = plugin;
        Config c = plugin.getConfig();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            String connectionUri = "jdbc:mysql://" + c.getString("mysql.ip") + ":" + c.getString("mysql.port") + "/" + c.getString("mysql.database") + "?autoReconnect=true&useGmtMillisForDatetimes=true&serverTimezone=UTC&useUnicode=true&characterEncoding=UTF-8&useSSL=false";
            connection = DriverManager.getConnection(connectionUri, c.getString("mysql.username"), c.getString("mysql.password"));
            connection.setAutoCommit(true);

            String jewelries_inventory_table = "CREATE TABLE IF NOT EXISTS `jewelries_inventory` ( `name` VARCHAR(50) NOT NULL, `jewelry` VARCHAR(50) NOT NULL) COLLATE='utf8_general_ci'";
            String jewelries_time_lamp_table = "CREATE TABLE IF NOT EXISTS `jewelries_time_lamp` ( `name` VARCHAR(50) NOT NULL DEFAULT '',`jewelry` VARCHAR(50) NOT NULL DEFAULT '', `time` BIGINT NOT NULL DEFAULT 0) COLLATE='utf8_general_ci'";
            String jewelries_dressed_table = "CREATE TABLE IF NOT EXISTS `jewelries_dressed` (`name` VARCHAR(50) NOT NULL DEFAULT '',`jewelry` VARCHAR(50) NOT NULL DEFAULT '') COLLATE='utf8_general_ci'";
            Statement createTable = connection.createStatement();
            createTable.executeUpdate(jewelries_inventory_table);
            createTable.executeUpdate(jewelries_time_lamp_table);
            createTable.executeUpdate(jewelries_dressed_table);


        } catch (SQLException ex) {
            ex.printStackTrace();
            plugin.getLogger().warning("无法连接数据库");
            plugin.getLogger().warning(c.getString("mysql.username") + "/" + c.getString("mysql.password"));
        } catch (ClassNotFoundException ex) {
            plugin.getLogger().warning("MySQL驱动程序丢失请在Plugins文件夹放入Dblib插件。");
        }
    }

    @Override
    public void join(Player player) {
        plugin.executorService.execute(()->{
            List<String> jewelriesInventories = new ArrayList<>();
            List<String> jewelriesDressed = new ArrayList<>();
            HashMap<String, Long> jewelriesTimeLamp = new HashMap<>();
            try {
                ResultSet jewelriesInventoriesResultSet = connection.createStatement().executeQuery("SELECT * FROM `jewelries_inventory` WHERE `name` = '"+player.getName()+"'");
                ResultSet jewelriesDressedResultSet = connection.createStatement().executeQuery("SELECT * FROM `jewelries_dressed` WHERE `name` = '"+player.getName()+"'");
                ResultSet jewelriesTimeLampResultSet = connection.createStatement().executeQuery("SELECT * FROM `jewelries_time_lamp` WHERE `name` = '"+player.getName()+"'");
                while (jewelriesInventoriesResultSet.next()) {
                    jewelriesInventories.add(jewelriesInventoriesResultSet.getString("jewelry"));
                }
                while (jewelriesDressedResultSet.next()) {
                    jewelriesDressed.add(jewelriesDressedResultSet.getString("jewelry"));
                }
                while (jewelriesTimeLampResultSet.next()) {
                    jewelriesTimeLamp.put(jewelriesTimeLampResultSet.getString("jewelry"),jewelriesTimeLampResultSet.getLong("time"));
                }

                ArrayList<String> timeoutList = new ArrayList<>();
                for (String s : jewelriesInventories) {
                    long time = jewelriesTimeLamp.get(s);
                    if (time == 0) continue;
                    if (System.currentTimeMillis() >= time){
                        timeoutList.add(s);
                        PreparedStatement preparedStatement = connection.prepareStatement("DELETE FROM `jewelries_time_lamp` WHERE `name` = ? AND `jewelry` = ?");
                        preparedStatement.setString(1,player.getName());
                        preparedStatement.setString(2,s);
                        preparedStatement.execute();
                        Thread.sleep(10);
                    }
                }

                Jewelry.playerJewelriesInventory.put(player,jewelriesInventories);
                Jewelry.playerDressedJewelries.put(player, jewelriesDressed);

                for (String s : timeoutList) {
                    Jewelry.playerJewelriesInventory.get(player).remove(s);
                    Jewelry.playerDressedJewelries.get(player).remove(s);
                    player.sendMessage(plugin.getText("timeout").replace("@jewelry",s));
                }


                for (String jewelry : jewelriesInventories) {
                    if (!Jewelry.playerJewelriesInventory.get(player).contains(jewelry)){
                        PreparedStatement preparedStatement = connection.prepareStatement("DELETE FROM `jewelries_inventory` WHERE `name` = ? AND `jewelry` = ?");
                        preparedStatement.setString(1,player.getName());
                        preparedStatement.setString(2,jewelry);
                        preparedStatement.execute();
                    }
                    Thread.sleep(10);
                }

                for (String jewelry : jewelriesDressed) {
                    if (!Jewelry.playerDressedJewelries.get(player).contains(jewelry)){
                        PreparedStatement preparedStatement = connection.prepareStatement("DELETE FROM `jewelries_dressed` WHERE `name`=? AND `jewelry`=?");
                        preparedStatement.setString(1,player.getName());
                        preparedStatement.setString(2,jewelry);
                        preparedStatement.execute();
                    }
                    Thread.sleep(10);
                }


            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
            plugin.setJewelries(player,Jewelry.playerDressedJewelries.get(player));
        });
    }

    @Override
    public void saveSingle(Player player, String jewelry, long timeout) {
        if (!Jewelry.playerJewelriesInventory.get(player).contains(jewelry)){
            Jewelry.playerJewelriesInventory.get(player).add(jewelry);
        }
        plugin.executorService.execute(()->{
            try {

                if (!connection.createStatement().executeQuery("SELECT * FROM `jewelries_inventory` WHERE `name` = '"+player.getName()+"' AND `jewelry` = '"+jewelry+"'").next()) {
                    PreparedStatement preparedStatement = connection.prepareStatement("INSERT INTO `jewelries_inventory` (`name`, `jewelry`) VALUES (?, ?)");
                    preparedStatement.setString(1, player.getName());
                    preparedStatement.setString(2, jewelry);
                    preparedStatement.execute();
                }

                if (connection.createStatement().executeQuery("SELECT * FROM `jewelries_time_lamp` WHERE `name` = '"+player.getName()+"' AND `jewelry` = '"+jewelry+"'").next()){
                    PreparedStatement preparedStatement = connection.prepareStatement("UPDATE `jewelries_time_lamp` SET `time`=? WHERE `name`=? AND `jewelry` = ?");
                    preparedStatement.setLong(1,timeout);
                    preparedStatement.setString(2,player.getName());
                    preparedStatement.setString(3,jewelry);
                }else {
                    PreparedStatement preparedStatement = connection.prepareStatement("INSERT INTO `jewelries_time_lamp` (`name`, `jewelry`, `time`) VALUES (?,?,?)");
                    preparedStatement.setString(1,player.getName());
                    preparedStatement.setString(2,jewelry);
                    preparedStatement.setLong(3,timeout);
                    preparedStatement.execute();
                }

            }catch (Exception e){
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public void dressSingle(Player player, String jewelry) {
        if (Jewelry.playerDressedJewelries.get(player).contains(jewelry)) return;
        if (jewelry != null){
            Jewelry.playerDressedJewelries.get(player).add(jewelry);
        }
        plugin.executorService.execute(()->{

            try {

                PreparedStatement preparedStatement = connection.prepareStatement("DELETE FROM `jewelries_dressed` WHERE `name`=?");
                preparedStatement.setString(1,player.getName());
                preparedStatement.execute();

                for (String s : Jewelry.playerDressedJewelries.get(player)) {
                    PreparedStatement statement = connection.prepareStatement("INSERT INTO `jewelries_dressed` (`name`, `jewelry`) VALUES (?, ?)");
                    statement.setString(1,player.getName());
                    statement.setString(2,s);
                    statement.execute();
                    Thread.sleep(10);
                }


            }catch (Exception e){
                throw new RuntimeException(e);
            }
        });
    }
}