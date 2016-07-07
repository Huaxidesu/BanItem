package cc.plugin.banitem.manager;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.configuration.ConfigurationSection;

import cc.plugin.banitem.CFG;
import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.check.ItemImport;
import cc.util.banitem.config.CommentedSection;
import cc.util.banitem.config.CommentedYamlConfig;
import cc.util.banitem.filemanager.AConfigManager;
import cc.util.banitem.pluginmodel.ABukkitPlugin;

public class ConfigMan extends AConfigManager{

    private boolean mSetNull=true;
    private boolean mRemoveBanedItemFromNBT=false;
    private boolean mRemoveNoUseItemFromNBT=false;
    private boolean mCheckItemId=false;
    private boolean mCheckItemDamage=false;

    public ConfigMan(ABukkitPlugin pPlugin){
        super(pPlugin,"1.2");
    }

    @Override
    public void addDefaults(){
        super.addDefaults();
        this.mConfig.addDefaultComments("BanItem","BanItem插件主配置");
        this.mConfig.addDefault("BanItem.Confiscate",true,"是否没收黑名单物品");
        this.mConfig.addDefault("BanItem.CheckInvWhenPlayerJoin",true,"当玩家登录的时候,检查登录的玩家背包里是否有黑名单物品","强制回收或没收请至少启用一项,否则检查将没有任何意义");
        this.mConfig.addDefault("BanItem.CheckInvDelayTicks",50,"玩家登陆多少Ticks后检查背包","请不要调的太小,太小可能会在没收东西是造成客户端崩溃");
        this.mConfig.addDefault("BanItem.CheckWhenPlayerSwitchItem",true,"是否在玩家切换手中物品的时候检查黑名单列表");
        this.mConfig.addDefault("BanItem.CheckBanItemInBlockNBT",true,"是否在方块的NBT中搜索黑名单物品");
        this.mConfig.addDefault("BanItem.CheckBlockAroundWhenPlace",false,"是否在玩家放置方块时检查方块周围是否有包含黑名单物品的方块");
        this.mConfig.addDefault("BanItem.ForceConfiscateWhenCheckInv",true,"检查背包时,强制回收背包里的黑名单物品,用于回收功能性饰品");
        this.mConfig.addDefault("BanItem.RemoveBanedItemFromNBT",false,"以下两项不建议开启,但是如果你服务器跑着没啥事开着也没事","从NBT中移除黑名单物品");
        this.mConfig.addDefault("BanItem.RemoveNoUseItemFromNBT",false,"从NBT中移除被禁用的物品");
        this.mConfig.addDefaultComments("Permission","权限节点配置");
        this.mConfig.addDefault("Permission.CheckItemId",false,"是否启用物品ID权限支持","未启用之前只有BanItem.bypass.ban这样是最细的权限","启用之后可以更细分到BanItem.bypass.ban.54的权限");
        this.mConfig.addDefault("Permission.CheckItemDamage",false,"是否启用物品子ID权限支持,必须先启用CheckItemId","启用之后可以更细分到BanItem.bypass.ban.54@1的权限");
        this.mConfig.addDefaultComments("Color","聊天窗口输出字体颜色设置","此配置可以活用,其实这就是消息的前缀");
        this.mConfig.addDefault("Color.Chat",CFG.chat_color,"插件输出的基础颜色");
        this.mConfig.addDefault("Color.Link",CFG.link_color,"带功能的文字颜色");
        this.mConfig.addDefault("Color.Help",CFG.help_color,"命令帮助字体颜色");
        this.mConfig.addDefault("Color.Command",CFG.cmd_color,"命令类字体颜色");
        this.mConfig.addDefault("Color.CfgWord",CFG.cfg_color,"配置类字体颜色");
        this.mConfig.addDefault("ChatPrefix","&c[&7BanItem&c]","消息前缀");
        
    }

    @Override
    public boolean reloadConfig(){
        if(!super.reloadConfig()){
            this.warn("配置文件载入失败");
            return false;
        }
        this.checkUpdate();
        this.addDefaults();
        this.mSetNull               =this.mConfig.getBoolean("BanItem.Confiscate"            );
        this.mRemoveBanedItemFromNBT=this.mConfig.getBoolean("BanItem.RemoveBanedItemFromNBT");
        this.mRemoveNoUseItemFromNBT=this.mConfig.getBoolean("BanItem.RemoveNoUseItemFromNBT");
        this.mCheckItemId           =this.mConfig.getBoolean("Permission.CheckItemId"        );
        this.mCheckItemDamage       =this.mConfig.getBoolean("Permission.CheckItemDamage"    );
        CFG.chat_color =this.mConfig.getString("Color.Chat"   ,CFG.chat_color);
        CFG.link_color =this.mConfig.getString("Color.Link"   ,CFG.link_color);
        CFG.help_color =this.mConfig.getString("Color.Help"   ,CFG.help_color);
        CFG.cmd_color  =this.mConfig.getString("Color.Command",CFG. cmd_color);
        CFG.cfg_color  =this.mConfig.getString("Color.CfgWord",CFG. cfg_color);
        CFG.chat_prefix=this.mConfig.getString("ChatPrefix"   ,CFG.chat_prefix);
        this.saveConfig();
        this.mPlugin.info("配置载入完毕");
        return true;
    }

    @Override
    protected boolean checkUpdate(){
        String tVersion=this.mConfig.getString("version","1.0");
        if(tVersion.equalsIgnoreCase("1.0")){ // 1.0-1.1
            tVersion="1.1";
            String[] paths=new String[]{"BanItem.BanList","BanItem.NoUseList"};
            for(String sPath : paths){
                CommentedSection listSec=this.mConfig.getConfigurationSection(sPath);
                if(listSec==null) listSec=this.mConfig.createSection(sPath);
                for(String sKeyItem : listSec.getKeys(false)){
                    CommentedSection itemSec=listSec.getConfigurationSection(sKeyItem);
                    if(itemSec==null) continue;
                    for(String sKeyDamage : itemSec.getKeys(false)){
                        CommentedSection damageSec=itemSec.getConfigurationSection(sKeyDamage);
                        if(damageSec==null) continue;
                        Map<String,Object> nbtValue=new HashMap<String,Object>();
                        for(String sNBTkey : damageSec.getKeys(false))
                            nbtValue.put(sNBTkey,damageSec.removeCommentedValue(sNBTkey));
                        damageSec.set("reason","");
                        damageSec.createSection("nbt",nbtValue);
                    }
                }
            }
            this.mPlugin.info("配置文件已经从1.0升级到1.1");
        }
        if(tVersion.equalsIgnoreCase("1.1")){// 1.1-1.2
            tVersion="1.2";
            CommentedYamlConfig tConfig=new CommentedYamlConfig();
            File opFile=null;
            String[] paths=new String[]{"BanList","NoUseList"};
            for(String sFile : paths){
                opFile=new File(this.mPlugin.getDataFolder(),sFile+".yml");
                tConfig.loadFromFile(opFile);
                ConfigurationSection tSec=this.mConfig.getConfigurationSection("BanItem."+sFile);
                this.mConfig.set("BanItem."+sFile,null);
                if(tSec==null) continue;
                for(String sNodekey : tSec.getKeys(false))
                    tConfig.set(sNodekey,tSec.get(sNodekey));
                tConfig.saveToFile(opFile);
            }
            opFile=new File(this.mPlugin.getDataFolder(),"NBTCheckList.yml");//NBTCheckList
            tConfig.loadFromFile(opFile);
            ItemImport importMan=new ItemImport((BanItem)this.mPlugin);
            importMan.putItem("NBTCheckList.yml",importMan.getSimpleItem(this.mConfig.getStringList("BanItem.NBTCheckList")));
            this.mConfig.set("BanItem.NBTCheckList",null);
            this.mPlugin.info("配置文件已经从1.1升级到1.2");
        }
        this.mConfig.set(SEC_CFG_VERSION,mVersion);
        return true;
    }

    public boolean isSetNull(){
        return this.mSetNull;
    }

    public boolean isRemoveBanedItemFromNBT(){
        return this.mRemoveBanedItemFromNBT;
    }

    public boolean isRemoveNoUseItemFromNBT(){
        return this.mRemoveNoUseItemFromNBT;
    }

    public boolean isCheckItemId(){
        return this.mCheckItemId;
    }

    public boolean isCheckItemDamage(){
        return this.mCheckItemDamage;
    }

}
