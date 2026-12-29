package cc.bukkitPlugin.banitem.manager;

import java.util.Arrays;
import java.util.HashSet;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.TConfigManager;

public class ConfigManager extends TConfigManager<BanItem>{

    private boolean mDefaultConfiscateOption=true;
    public final HashSet<Material> mNoAirBlocks=new HashSet<>();

    public ConfigManager(BanItem pPlugin){
        super(pPlugin,"2.0");
    }

    @Override
    public void addDefaults(){
        super.addDefaults();

        this.mConfig.addDefault("BanItem.DefaultReason",BanData.mDefaultReason,"新增禁用物品时,默认的禁用理由");
        this.mConfig.addDefault("BanItem.DefaultConfiscateOption",true,"新增禁用物品时,没收选项的默认值");
        this.mConfig.addDefault("ProtectMark.Enable",true,"是否启用设施保护标记的方块/物品拦截；关闭后数据保留，命令仍可管理");
        this.mConfig.addDefaultComments("BanItem","BanItem插件主配置");
        this.mConfig.addDefault("BanItem.BlocksNotSetToAir",Arrays.asList(new String[]{Material.BEDROCK.name()}),"在进行方块检查时,不没收的地上方块,不支持子id","例如,ban了基岩,并且设置了没收","但是这样会导致在玩家右键基岩时,基岩方块会直接消失","所以只要把基岩方块的名字或者数字id添加到此处即可");
        this.mConfig.addDefaultComments("Permission","权限节点配置");

        this.mConfig.addDefaultComments("Color","聊天窗口输出字体颜色设置","此配置可以活用,其实这就是消息的前缀");
        this.mConfig.addDefault("Color.Link",CFG.link_color,"带功能的文字颜色");
        this.mConfig.addDefault("Color.Help",CFG.help_color,"命令帮助字体颜色");
        this.mConfig.addDefault("Color.Command",CFG.cmd_color,"命令类字体颜色");
        this.mConfig.addDefault("Color.CfgWord",CFG.cfg_color,"配置类字体颜色");
    }

    @Override
    public boolean reloadConfig(CommandSender pSender){
        if(!super.reloadConfig(pSender)){
            Log.severe(pSender,C("MsgErrorHappendWhenReloadConfig"));
            return false;
        }
        this.checkUpdate();
        this.addDefaults();

        this.mDefaultConfiscateOption=this.mConfig.getBoolean("BanItem.DefaultConfiscateOption",this.mDefaultConfiscateOption);
        // Color Prefix
        CFG.link_color=this.mConfig.getString("Color.Link",CFG.link_color);
        CFG.help_color=this.mConfig.getString("Color.Help",CFG.help_color);
        CFG.cmd_color=this.mConfig.getString("Color.Command",CFG.cmd_color);
        CFG.cfg_color=this.mConfig.getString("Color.CfgWord",CFG.cfg_color);
        //BanItem.DefaultReason
        BanData.mDefaultReason=this.mConfig.getString("BanItem.DefaultReason",BanData.mDefaultReason);
        BanData.mDefaultConfiscate=this.mConfig.getBoolean("BanItem.DefaultConfiscateOption",BanData.mDefaultConfiscate);
        this.loadBlockMaterials(pSender);;

        this.reloadModles(pSender);
        Log.info(pSender,C("MsgConfigReloaded"));
        return this.saveConfig(null);
    }

    private void loadBlockMaterials(CommandSender pSender){
        this.mNoAirBlocks.clear();
        for(String sStr : this.mConfig.getStringList("BanItem.BlocksNotSetToAir")){
            Material tMate=ItemManager.getMaterial(sStr);
            if(tMate==null){
                Log.warn("配置项 BanItem.BlocksNotSetToAir 中配置的 "+sStr+" 物品不存在");
            }else if(!tMate.isBlock()){
                Log.warn("配置项 BanItem.BlocksNotSetToAir 中配置的 "+sStr+" 不是方块");
            }else{
                this.mNoAirBlocks.add(tMate);
            }
        }
    }

    public boolean getDefaultConfiscateOption(){
        return this.mDefaultConfiscateOption;
    }
}