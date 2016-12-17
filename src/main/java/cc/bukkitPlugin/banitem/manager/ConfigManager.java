package cc.bukkitPlugin.banitem.manager;

import java.io.File;
import java.util.HashSet;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.check.datanode.BanData;
import cc.bukkitPlugin.banitem.check.itemlist.ItemHandler;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.util.Function;
import cc.bukkitPlugin.util.Log;
import cc.bukkitPlugin.util.config.CommentedValue;
import cc.bukkitPlugin.util.plugin.manager.fileManager.AConfigManager;

public class ConfigManager extends AConfigManager<BanItem>{

    private boolean mCheckItemId=false;
    private boolean mCheckItemDamage=false;
    private boolean mCheckBlockAroundWhenPlace=false;
    private boolean mDefaultConfiscateOption=true;
    public final HashSet<Material> mNoAirBlocks=new HashSet<>();

    public ConfigManager(BanItem pPlugin){
        super(pPlugin,"2.0");
    }

    @Override
    public void addDefaults(){
        super.addDefaults();

        CommentedValue tValue=this.mConfig.getCommentedValue(ItemManager.NODE_INHERT_SETTING);
        if(tValue==null||!tValue.hasComments()){
            StringBuilder tComment=new StringBuilder("BanItem世界物品继承列表,格式和例子: ").append('\n');
            tComment.append("InhertItemList:\n");
            tComment.append("  world:\n");
            tComment.append("    "+WorldItemList.NODE_INHERT+":\n");
            tComment.append("    # 继承自全局世界配置\n");
            tComment.append("    - "+ItemHandler.mDefaultWorld.getRawKey()).append('\n');
            tComment.append("    # 此处设置自定义物品列表,物品配置读取自BanItem"+File.separator+ItemManager.PREFER_ITEM_DIR+"***.yml下\n");
            tComment.append("    # 什么是自定义物品列表? 例如你把ic2 mod里ban掉的物品整理出来放到了ic2.yml中,那么换周目的时候,只要把ic2.yml放到"+ItemManager.PREFER_ITEM_DIR+",这样新周目ic2的物品就不需要重新去ban了\n");
            tComment.append("    "+WorldItemList.NODE_PREFER+":\n");
            tComment.append("    - ic2\n");
            tComment.append("  # 你也可以为全局世界配置继承设置和自定义物品列表设置\n");
            tComment.append("  "+ItemHandler.mDefaultWorld.getRawKey()+":\n");
            tComment.append("    # 例如全局世界设置自定义列表thaumcraft的配置,那么继承了默认世界或者未配置继承设置的世界都会继承自定义列表thaumcraft的配置\n");
            tComment.append("    "+WorldItemList.NODE_PREFER+":\n");
            tComment.append("    - thaumcraft\n");
            tComment.append("  main:\n");
            tComment.append("    "+WorldItemList.NODE_INHERT+":\n");
            tComment.append("    - world\n");
            tComment.append("只有在此配置中配置过的世界,命令中的w,world参数才能生效\n");
            tComment.append("每个世界自己的列表在 BanItem"+File.separator+ItemManager.WORLD_ITEM_DIR+"世界名 下\n");
            this.mConfig.setComments(ItemManager.NODE_INHERT_SETTING,tComment.toString().split("\n"));
        }

        this.mConfig.addDefault("BanItem.DefaultReason",BanData.getDefaultData().mReason,"新增禁用物品时,默认的禁用理由");
        this.mConfig.addDefault("BanItem.DefaultConfiscateOption",true,"新增禁用物品时,没收选项的默认值");
        this.mConfig.addDefaultComments("BanItem","BanItem插件主配置");
        this.mConfig.addDefault("BanItem.CheckInvWhenPlayerJoin",true,"当玩家登录的时候,检查登录的玩家背包里是否有禁用的物品(检查inv权限)");
        this.mConfig.addDefault("BanItem.CheckInvDelayTicks",50,"玩家登陆多少Ticks后检查背包","太小可能会在没收东西时造成客户端崩溃");
        this.mConfig.addDefault("BanItem.CheckWhenPlayerSwitchItem",true,"是否在玩家切换手中物品的时候检禁用物品(检查hold,inv权限)");
        this.mConfig.addDefault("BanItem.CheckBanItemInBlockNBT",true,"是否在方块的NBT中搜索禁用物品(检查inv权限)");
        this.mConfig.addDefault("BanItem.CheckBlockAroundWhenPlace",false,"是否在玩家放置方块时检查方块周围是否是或者有包含禁用物品的方块(检查inv权限)");
        this.mConfig.addDefault("BanItem.RemoveItemFromNBT",false,"是否从NBT中移除设置了没收的物品");
        this.mConfig.addDefault("BanItem.BlocksNotSetToAir",Function.asList(new String[]{Material.BEDROCK.name()}),"在进行方块检查时,不没收的地上方块,不支持子id","例如,ban了基岩,并且设置了没收","但是这样会导致在玩家右键基岩时,基岩方块会直接消失","所以只要把基岩方块的名字或者数字id添加到此处即可");
        this.mConfig.addDefaultComments("Permission","权限节点配置");
        this.mConfig.addDefault("Permission.CheckItemId",false,"是否启用物品ID权限支持","未启用之前只有BanItem.bypass.use这样是最细的权限","启用之后可以更细分到BanItem.bypass.use.54的权限");
        this.mConfig.addDefault("Permission.CheckItemDamage",false,"是否启用物品子ID权限支持,必须先启用CheckItemId","启用之后可以更细分到BanItem.bypass.use.54@1的权限");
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

        this.mCheckItemId=this.mConfig.getBoolean("Permission.CheckItemId",this.mCheckItemId);
        this.mCheckItemDamage=this.mConfig.getBoolean("Permission.CheckItemDamage",this.mCheckItemDamage);
        this.mCheckBlockAroundWhenPlace=this.mConfig.getBoolean("BanItem.CheckBlockAroundWhenPlace",this.mCheckBlockAroundWhenPlace);
        this.mDefaultConfiscateOption=this.mConfig.getBoolean("BanItem.DefaultConfiscateOption",this.mDefaultConfiscateOption);

        CFG.link_color=this.mConfig.getString("Color.Link",CFG.link_color);
        CFG.help_color=this.mConfig.getString("Color.Help",CFG.help_color);
        CFG.cmd_color=this.mConfig.getString("Color.Command",CFG.cmd_color);
        CFG.cfg_color=this.mConfig.getString("Color.CfgWord",CFG.cfg_color);
        
        //BanItem.DefaultReason
        BanData tData=BanData.getDefaultData();
        tData.mReason=this.mConfig.getString("BanItem.DefaultReason",tData.mReason);
        tData.mConfiscate=this.mConfig.getBoolean("BanItem.DefaultConfiscateOption",tData.mConfiscate);

        Log.info(pSender,C("MsgConfigReloaded"));

        Log.info(pSender,">放置方块时检查周围方块: "+this.mCheckBlockAroundWhenPlace);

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

    public boolean isCheckBlockAroundWhenPlace(){
        return this.mCheckBlockAroundWhenPlace;
    }

    public boolean isCheckItemId(){
        return this.mCheckItemId;
    }

    public boolean isCheckItemDamage(){
        return this.mCheckItemDamage;
    }

}
