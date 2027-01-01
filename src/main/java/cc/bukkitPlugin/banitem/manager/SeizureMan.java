package cc.bukkitPlugin.banitem.manager;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.nmsutil.NMSUtil;
import cc.bukkitPlugin.commons.plugin.manager.AManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.bukkitPlugin.commons.tellraw.ClickEvent;
import cc.bukkitPlugin.commons.tellraw.HoverEvent;
import cc.bukkitPlugin.commons.tellraw.Tellraw;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.reflect.MethodUtil;

/**
 * 违禁物品没收播报管理器
 * <p>
 * 在插件原有的“仅提示当事人”之外,把没收结果广播给全服,并在末尾附加一个可点击的围观按钮,
 * 管理员点击后传送到被没收物品的玩家所在地点
 * </p>
 * <p>
 * 播报不经过 {@link Log#send(CommandSender,String)},因为该方法受 LogLevel 过滤,
 * 线上若把日志等级设为 SEVERE,播报会被整体丢弃
 * </p>
 */
public class SeizureMan extends AManager<BanItem> implements IConfigModel{

    /** 配置根节点 */
    public static final String SEC_ROOT="SeizureBroadcast";

    private static final String[] NMS_ITEM_NAME_METHODS=new String[]{"func_82833_r","getDisplayName"};
    private static Method mNMSItemNameMethod=null;
    private static boolean mNMSItemNameMethodChecked=false;

    private boolean mEnabled=true;
    private String mPrefix="§8[§c没收§8] ";
    private String mTemplate="";
    private String mInventoryTemplate="";
    private static final String DEFAULT_BLOCK_TEMPLATE="§f%player% §7在 §b%world% §7被没收了禁用方块 §f%block% §8(%reason%§8)";
    private String mBlockTemplate=DEFAULT_BLOCK_TEMPLATE;
    private String mProtectPrefix="§8[§c保护§8] ";
    private String mProtectTemplate="§f%player% §7试图破坏受保护的方块 §f%block% §8(%world% %x%,%y%,%z%, %reason%)";
    private String mButton="";
    private boolean mButtonNewLine=true;
    private String mButtonHover="";
    private String mTeleportCommand="";
    private long mCooldownMillis=3000L;
    private int mMaxInventoryMessages=8;

    /** 去重表,键为“玩家名|通道|物品名”,值为上次播报的时间戳 */
    private final Map<String,Long> mLastNotify=new HashMap<>();
    private static final int DEDUP_CACHE_LIMIT=512;

    public SeizureMan(BanItem pPlugin){
        super(pPlugin);
        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        pConfig.addDefaultComments(SEC_ROOT,"违禁物品没收播报设置","在玩家因禁用物品被没收时向全服播报,并附带一个可点击的围观按钮","物品模板变量: %player% 玩家名, %world% 世界名, %x% %y% %z% 坐标, %item% 物品名, %amount% 数量, %reason% 禁用理由; BlockTemplate 另支持 %block% 方块名");
        pConfig.addDefault(SEC_ROOT+".Enable",true,"是否启用没收播报");
        pConfig.addDefault(SEC_ROOT+".Prefix","§8[§c没收§8] ","播报前缀,可用 & 颜色码");
        pConfig.addDefault(SEC_ROOT+".Template","§f%player% §7在 §b%world% §7被没收了 §f%item% §7×§e%amount% §8(%reason%§8)","逐件没收时使用的播报内容");
        pConfig.addDefault(SEC_ROOT+".InventoryTemplate","§f%player% §7在 §b%world% §7被没收了 §f%item% §7共 §e%amount% §7件 §8(%reason%§8)","登录或换世界整包扫描时使用的播报内容");
        pConfig.addDefault(SEC_ROOT+".BlockTemplate",DEFAULT_BLOCK_TEMPLATE,"禁用方块被移除后使用的播报内容,可用变量: %player% %world% %x% %y% %z% %block% %reason%");
        pConfig.addDefault(SEC_ROOT+".Button","  §8[§b围观§8]","播报末尾的按钮文字,留空则不生成按钮");
        pConfig.addDefault(SEC_ROOT+".ButtonNewLine",true,"按钮是否另起一行","1.7.10 的聊天行宽度有限,长句与按钮放在同一行会被拆行并截断按钮");
        pConfig.addDefault(SEC_ROOT+".ButtonHover","§7点击传送到 §f%player% §7所在位置","按钮的悬浮提示");
        pConfig.addDefault(SEC_ROOT+".TeleportCommand","banitem tp %player%","点击按钮时执行的命令,以点击者身份执行");
        pConfig.addDefault(SEC_ROOT+".CooldownMillis",3000L,"同一玩家同一物品的播报最短间隔(毫秒)","拾取事件在物品未消失时会反复触发,需要该间隔避免刷屏");
        pConfig.addDefault(SEC_ROOT+".MaxInventoryMessages",8,"一次整包扫描最多播报几种物品");
        pConfig.addDefault(SEC_ROOT+".ProtectPrefix","§8[§c保护§8] ","试图破坏受保护方块时的全服播报前缀,可用 & 颜色码");
        pConfig.addDefault(SEC_ROOT+".ProtectTemplate","§f%player% §7试图破坏受保护的方块 §f%block% §8(%world% %x%,%y%,%z%, %reason%)","试图破坏受保护方块时的全服播报内容,可用变量: %player% %block% %world% %x% %y% %z% %reason% %id%");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        this.mEnabled=pConfig.getBoolean(SEC_ROOT+".Enable",Boolean.TRUE).booleanValue();
        this.mPrefix=Log.color(pConfig.getString(SEC_ROOT+".Prefix","§8[§c没收§8] "));
        this.mTemplate=pConfig.getString(SEC_ROOT+".Template","§f%player% §7在 §b%world% §7被没收了 §f%item% §7×§e%amount% §8(%reason%§8)");
        this.mInventoryTemplate=pConfig.getString(SEC_ROOT+".InventoryTemplate","§f%player% §7在 §b%world% §7被没收了 §f%item% §7共 §e%amount% §7件 §8(%reason%§8)");
        this.mBlockTemplate=pConfig.getString(SEC_ROOT+".BlockTemplate",DEFAULT_BLOCK_TEMPLATE);
        this.mButton=pConfig.getString(SEC_ROOT+".Button","  §8[§b围观§8]");
        this.mButtonNewLine=pConfig.getBoolean(SEC_ROOT+".ButtonNewLine",Boolean.TRUE).booleanValue();
        this.mButtonHover=pConfig.getString(SEC_ROOT+".ButtonHover","§7点击传送到 §f%player% §7所在位置");
        this.mTeleportCommand=pConfig.getString(SEC_ROOT+".TeleportCommand","banitem tp %player%");
        this.mCooldownMillis=pConfig.getLong(SEC_ROOT+".CooldownMillis",Long.valueOf(3000L)).longValue();
        this.mMaxInventoryMessages=pConfig.getInt(SEC_ROOT+".MaxInventoryMessages",Integer.valueOf(8)).intValue();
        this.mProtectPrefix=Log.color(pConfig.getString(SEC_ROOT+".ProtectPrefix","§8[§c保护§8] "));
        this.mProtectTemplate=pConfig.getString(SEC_ROOT+".ProtectTemplate","§f%player% §7试图破坏受保护的方块 §f%block% §8(%world% %x%,%y%,%z%, %reason%)");
        if(this.mCooldownMillis<0L)
            this.mCooldownMillis=0L;
        if(this.mMaxInventoryMessages<1)
            this.mMaxInventoryMessages=1;
        this.mLastNotify.clear();
    }

    /**
     * 播报一次逐件没收
     *
     * @param pPlayer
     *            被没收的玩家
     * @param pItem
     *            被没收的物品,调用时该物品应当已经从背包移除
     * @param pReason
     *            禁用理由
     */
    public void notifySeizure(Player pPlayer,ItemStack pItem,String pReason){
        if(!this.mEnabled||pPlayer==null||!BukkitUtil.isValidItem(pItem))
            return;
        String tItemName=getItemName(pItem);
        if(!this.canNotify(pPlayer.getName()+"|item|"+tItemName))
            return;
        Map<String,String> tPlaceholders=this.newPlaceholders(pPlayer);
        tPlaceholders.put("item",tItemName);
        tPlaceholders.put("amount",String.valueOf(pItem.getAmount()));
        tPlaceholders.put("reason",pReason==null?"":pReason);
        this.broadcast(this.mTemplate,tPlaceholders);
    }

    /**
     * 播报一次整包扫描的没收结果
     *
     * @param pPlayer
     *            被没收的玩家
     * @param pItems
     *            物品名到件数的映射,需保持插入顺序
     * @param pReasons
     *            物品名到禁用理由的映射
     */
    public void notifyInventory(Player pPlayer,Map<String,Integer> pItems,Map<String,String> pReasons){
        if(!this.mEnabled||pPlayer==null||pItems==null||pItems.isEmpty())
            return;
        int tSent=0;
        for(Map.Entry<String,Integer> sEntry:pItems.entrySet()){
            if(tSent>=this.mMaxInventoryMessages)
                break;
            String tItemName=sEntry.getKey();
            if(!this.canNotify(pPlayer.getName()+"|inventory|"+tItemName))
                continue;
            Map<String,String> tPlaceholders=this.newPlaceholders(pPlayer);
            tPlaceholders.put("item",tItemName);
            tPlaceholders.put("amount",String.valueOf(sEntry.getValue()));
            String tReason=pReasons==null?null:pReasons.get(tItemName);
            tPlaceholders.put("reason",tReason==null?"":tReason);
            this.broadcast(this.mInventoryTemplate,tPlaceholders);
            tSent++;
        }
        if(pItems.size()>this.mMaxInventoryMessages){
            this.mPlugin.getLogger().info("[没收播报] 玩家 "+pPlayer.getName()+" 还有 "+(pItems.size()-this.mMaxInventoryMessages)+" 种未播报物品,已超出单次上限");
        }
    }

    /**
     * 播报一次已实际移除的禁用方块。
     * <p>
     * 方块没收是一次性状态变化，不走物品拾取所用的名称冷却；每次成功移除各播报一次。
     * 调用方必须先确认方块已经移除，并在移除前生成 {@link BlockSeizure} 快照。
     * </p>
     *
     * @param pTarget
     *            方块没收快照
     * @return 本次是否实际发出播报（总开关关闭或快照为空返回 false）
     */
    public boolean notifyBlockSeizure(BlockSeizure pTarget){
        if(!this.mEnabled||pTarget==null)
            return false;
        Map<String,String> tPlaceholders=pTarget.newPlaceholders();
        this.broadcastRendered(this.mPrefix,renderOnce(this.mBlockTemplate,tPlaceholders),tPlaceholders);
        return true;
    }

    /**
     * 非管理员试图破坏受保护方块时向全服播报；同一玩家同一方块受 CooldownMillis 节流。
     * @return 本次是否实际发出播报（总开关关闭或冷却中返回 false）
     */
    public boolean notifyProtectBlockAttempt(Player pPlayer,Block pBlock,String pBlockName,String pMarkId){
        if(!this.mEnabled||pPlayer==null||pBlock==null)
            return false;
        String tKey=pPlayer.getName()+"|protect|"+pBlock.getWorld().getName()+"|"+pBlock.getX()+"|"+pBlock.getY()+"|"+pBlock.getZ();
        if(!this.canNotify(tKey))
            return false;
        Map<String,String> tPlaceholders=this.newPlaceholders(pPlayer);
        tPlaceholders.put("world",pBlock.getWorld().getName());
        tPlaceholders.put("x",String.valueOf(pBlock.getX()));
        tPlaceholders.put("y",String.valueOf(pBlock.getY()));
        tPlaceholders.put("z",String.valueOf(pBlock.getZ()));
        tPlaceholders.put("block",pBlockName==null?pBlock.getType().name():pBlockName);
        tPlaceholders.put("reason","该方块受公共设施保护");
        tPlaceholders.put("id",pMarkId==null?"":pMarkId);
        this.broadcastWithPrefix(this.mProtectPrefix,this.mProtectTemplate,tPlaceholders);
        return true;
    }

    /** 构造一条播报并广播给全服 */
    private void broadcast(String pTemplate,Map<String,String> pPlaceholders){
        this.broadcastWithPrefix(this.mPrefix,pTemplate,pPlaceholders);
    }

    private void broadcastWithPrefix(String pPrefix,String pTemplate,Map<String,String> pPlaceholders){
        this.broadcastRendered(pPrefix,apply(pTemplate,pPlaceholders),pPlaceholders);
    }

    private void broadcastRendered(String pPrefix,String pBody,Map<String,String> pPlaceholders){
        Tellraw tLine=new Tellraw((pPrefix==null?"":pPrefix)+(pBody==null?"":pBody));
        Tellraw tButton=this.newButton(pPlaceholders);
        if(tButton!=null&&!this.mButtonNewLine)
            tLine.addExtra(tButton);
        this.send(tLine);
        if(tButton!=null&&this.mButtonNewLine)
            this.send(tButton);
    }

    /** 生成围观按钮,配置为空时返回 null */
    private Tellraw newButton(Map<String,String> pPlaceholders){
        if(this.mButton==null||this.mButton.isEmpty())
            return null;
        String tCommand=apply(this.mTeleportCommand,pPlaceholders);
        if(tCommand==null||tCommand.trim().isEmpty())
            return null;
        tCommand=tCommand.trim();
        if(!tCommand.startsWith("/"))
            tCommand="/"+tCommand;
        Tellraw tButton=new Tellraw(this.mButton);
        tButton.getChatStyle().setClickEvent(ClickEvent.Action.run_command,tCommand);
        String tHover=apply(this.mButtonHover,pPlaceholders);
        if(tHover!=null&&!tHover.isEmpty())
            tButton.getChatStyle().setHoverEvent(HoverEvent.Action.show_text,tHover);
        return tButton;
    }

    /** 发送一条组件消息,同时写入控制台与插件日志 */
    private void send(Tellraw pLine){
        String tPlain=pLine.toSimpleString();
        try{
            pLine.boardcast();
        }catch(Throwable t){
            Log.warn("没收播报发送失败: "+t.getMessage());
        }
        // 同步到其它子服：接收端会去掉颜色码、统一灰化并加来源服前缀，
        // 围观按钮不跨服 —— 那个命令指向本服玩家，在别的服执行没有意义。
        cc.bukkitPlugin.banitem.util.CrossServerBroadcast.publish(tPlain);
        try{
            Bukkit.getConsoleSender().sendMessage(tPlain);
        }catch(Throwable ignore){}
        this.mPlugin.getLogger().info("[没收播报] "+tPlain);
    }

    private Map<String,String> newPlaceholders(Player pPlayer){
        Map<String,String> tPlaceholders=new LinkedHashMap<>();
        Location tLoc=pPlayer.getLocation();
        tPlaceholders.put("player",pPlayer.getName());
        tPlaceholders.put("world",pPlayer.getWorld().getName());
        tPlaceholders.put("x",String.valueOf(tLoc.getBlockX()));
        tPlaceholders.put("y",String.valueOf(tLoc.getBlockY()));
        tPlaceholders.put("z",String.valueOf(tLoc.getBlockZ()));
        return tPlaceholders;
    }

    /** 判断该键是否已经超过冷却时间,未超过则返回 false */
    private boolean canNotify(String pKey){
        long tNow=System.currentTimeMillis();
        Long tLast=this.mLastNotify.get(pKey);
        if(tLast!=null&&tNow-tLast.longValue()<this.mCooldownMillis)
            return false;
        if(this.mLastNotify.size()>DEDUP_CACHE_LIMIT)
            this.mLastNotify.clear();
        this.mLastNotify.put(pKey,Long.valueOf(tNow));
        return true;
    }

    /** 替换模板中的 %key% 占位符 */
    public static String apply(String pTemplate,Map<String,String> pPlaceholders){
        String tResult=pTemplate==null?"":pTemplate;
        if(pPlaceholders==null||pPlaceholders.isEmpty())
            return tResult;
        for(Map.Entry<String,String> sEntry:pPlaceholders.entrySet()){
            String tValue=sEntry.getValue();
            tResult=tResult.replace("%"+sEntry.getKey()+"%",tValue==null?"":tValue);
        }
        return tResult;
    }

    /** 方块显示名：优先复用物品的本地化名，解析失败时退回材料名。 */
    public static String getBlockName(Material pType,byte pData){
        if(pType==null)
            return "未知方块";
        try{
            String tName=getItemName(new ItemStack(pType,1,pData));
            if(tName!=null&&!tName.isEmpty())
                return tName;
        }catch(Throwable ignore){}
        return pType.name();
    }

    /**
     * 按方块没收快照渲染播报模板。
     * <p>
     * 与旧模板的逐项替换不同，这里只扫描原始模板一次；玩家名、方块名或理由中即使含有
     * 形如 %player% 的文本，也只作为普通文字保留，不会被其它字段二次替换。
     * </p>
     */
    public static String formatBlockTemplate(String pTemplate,BlockSeizure pTarget){
        if(pTemplate==null)
            return "";
        if(pTarget==null)
            return pTemplate;
        return renderOnce(pTemplate,pTarget.newPlaceholders());
    }

    private static final Pattern PLACEHOLDER=Pattern.compile("%([a-zA-Z0-9_]+)%");

    /** 单次扫描替换；未知占位符原样保留，插入值不参与后续匹配。 */
    private static String renderOnce(String pTemplate,Map<String,String> pPlaceholders){
        if(pTemplate==null||pTemplate.isEmpty()||pPlaceholders==null||pPlaceholders.isEmpty())
            return pTemplate==null?"":pTemplate;
        Matcher tMatcher=PLACEHOLDER.matcher(pTemplate);
        StringBuffer tResult=new StringBuffer(pTemplate.length()+32);
        while(tMatcher.find()){
            String tKey=tMatcher.group(1);
            String tValue=pPlaceholders.get(tKey);
            if(tValue==null&&!pPlaceholders.containsKey(tKey))
                tValue=tMatcher.group(0);
            tMatcher.appendReplacement(tResult,Matcher.quoteReplacement(tValue==null?"":tValue));
        }
        tMatcher.appendTail(tResult);
        return tResult.toString();
    }

    /**
     * 获取物品的显示名
     * <p>
     * 优先使用自定义显示名,其次通过反射取 NMS 物品的本地化名,全部失败时回落为材质名
     * </p>
     */
    public static String getItemName(ItemStack pItem){
        if(!BukkitUtil.isValidItem(pItem))
            return "";
        try{
            if(pItem.hasItemMeta()){
                ItemMeta tMeta=pItem.getItemMeta();
                if(tMeta!=null&&tMeta.hasDisplayName()){
                    String tDisplay=tMeta.getDisplayName();
                    if(tDisplay!=null&&!tDisplay.isEmpty())
                        return tDisplay;
                }
            }
        }catch(Throwable ignore){}
        String tName=null;
        Method tMethod=getNMSItemNameMethod();
        if(tMethod!=null){
            try{
                Object tNMSItem=NMSUtil.getNMSItem(pItem);
                if(tNMSItem!=null){
                    Object tResult=MethodUtil.invokeMethod(tMethod,tNMSItem);
                    if(tResult instanceof String)
                        tName=(String)tResult;
                }
            }catch(Throwable ignore){}
        }
        if(tName==null||tName.isEmpty())
            return pItem.getType().name();
        return tName;
    }

    /** 反射获取 NMS 物品的显示名方法,只探测一次 */
    private static synchronized Method getNMSItemNameMethod(){
        if(mNMSItemNameMethodChecked)
            return mNMSItemNameMethod;
        mNMSItemNameMethodChecked=true;
        Class<?> tClazz=NMSUtil.clazz_NMSItemStack;
        if(tClazz==null)
            return null;
        for(String sMethodName:NMS_ITEM_NAME_METHODS){
            try{
                Method tMethod=MethodUtil.getMethod(tClazz,sMethodName,new Class<?>[0],false);
                if(tMethod!=null){
                    tMethod.setAccessible(true);
                    mNMSItemNameMethod=tMethod;
                    break;
                }
            }catch(Throwable ignore){}
        }
        return mNMSItemNameMethod;
    }

}