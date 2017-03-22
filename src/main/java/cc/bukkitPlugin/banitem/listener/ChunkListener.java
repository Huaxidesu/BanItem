package cc.bukkitPlugin.banitem.listener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.check.ItemCheck;
import cc.bukkitPlugin.banitem.check.itemlist.WorldItemList;
import cc.bukkitPlugin.banitem.manager.ItemManager;
import cc.bukkitPlugin.banitem.util.NoCaseKey;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.AListener;
import cc.bukkitPlugin.commons.plugin.INeedClose;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.commons.commentedyaml.CommentedSection;
import cc.commons.commentedyaml.CommentedYamlConfig;

public class ChunkListener extends AListener<BanItem> implements IConfigModel,INeedClose{

    public static class ChunkCheckTask implements Runnable{

        public final Chunk mChunk;
        protected ChunkListener mListener;
        private boolean mCancel=false;

        public ChunkCheckTask(Chunk pCheckChunk,ChunkListener plistener){
            this.mChunk=pCheckChunk;
            this.mListener=plistener;
        }

        public void setCancel(){
            this.mCancel=true;
        }

        public boolean isCancel(){
            return this.mCancel;
        }

        @Override
        public void run(){
            ItemCheck tChechMan=this.mListener.getItemCheckMan();
            WorldItemList tItemList=this.mListener.getItemManager().getWorldTypeItem(NoCaseKey.create(this.mChunk.getWorld().getName()));
            long tTime=System.currentTimeMillis();
            for(int sPosY=0;sPosY<mChunk.getWorld().getMaxHeight();sPosY++)
                for(int sIndex=0;sIndex<256;sIndex++){
                    if(this.mCancel)
                        break;
                    Block tBlock=this.mChunk.getBlock(sIndex/16,sPosY,sIndex%16);
                    int tTypeId=tBlock.getTypeId();
                    if(tTypeId!=0&&!this.mListener.mSkipMates.contains(tTypeId)){
                        if(tChechMan.isFullFlagAndConfiscateBlock(tBlock,tItemList.getItemData(Material.getMaterial(tTypeId)))){
                            Bukkit.getScheduler().runTaskLater(BanItem.getInstance(),new SetBlockTask(tBlock,Material.AIR),0);
                        }
                    }
                }
            tTime=System.currentTimeMillis()-tTime;
            Log.developInfo("Chunk Check: "+this.mChunk.getX()+"-"+this.mChunk.getZ()+" Cost "+tTime+"ms(cancel:"+this.mCancel+")");
            this.mListener.removeCheckChunk(this.mChunk);
        }
    }

    public static class SetBlockTask implements Runnable{

        protected Block mBlock;
        protected Material mNewType;

        public SetBlockTask(Block pBlock,Material pNewType){
            this.mBlock=pBlock;
            this.mNewType=pNewType;
        }

        @Override
        public void run(){
            this.mBlock.setType(this.mNewType);
        }
    }

    protected static ArrayList<String> mDefaultSkipMates=new ArrayList<>();

    /** 是否在区块加载时检查方块 */
    protected boolean mEnableCheck=false;
    /** 是否在区块卸载时中止对此区块的检查 */
    protected boolean mStopOnUnoad=true;
    /** 跳过检查的方块 */
    protected TreeSet<Integer> mSkipMates=new TreeSet<>();
    /** 正在检查的区块 */
    protected Map<Long,ChunkCheckTask> mDoingTasks=Collections.synchronizedMap(new LinkedHashMap<Long,ChunkCheckTask>());
    /** 检查线程池 */
    protected ExecutorService mThreadPool=Executors.newFixedThreadPool(10);

    protected ItemCheck mCheckMan;
    protected ItemManager mItemMan;

    static{
        for(int i=1;i<=20;i++){
            ChunkListener.mDefaultSkipMates.add(Material.getMaterial(i).name());
        }
    }

    public ChunkListener(BanItem pPlugin){
        super(pPlugin);

        this.mPlugin.registerCloseModel(this);
        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        CommentedSection tMainSec=pConfig.getOrCreateSection("BlackBlockSetting","黑名单方块检查设置","注意,黑名单方块的定义为禁止了所有权限的方块");
        tMainSec.addDefault("EnableSearchOnChunkLoad",this.mEnableCheck,"是否启用黑名单方块的检查,设置为false就等于关闭此功能");
        tMainSec.addDefault("StopCheckWhenChunkUnload",this.mStopOnUnoad,"是否在区块卸载时中止对此区块的检查","最好启用该项,否则任务队列可能会无限长而导致各种隐藏的问题");
        tMainSec.addDefault("SkipBlocks",ChunkListener.mDefaultSkipMates,"跳过检查的方块,用于加快检查速度");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        CommentedSection tMainSec=pConfig.getOrCreateSection("BlackBlockSetting","黑名单方块检查设置","注意,黑名单方块的定义为禁止了所有权限的方块");
        this.mEnableCheck=tMainSec.getBoolean("EnableSearchOnChunkLoad",this.mEnableCheck);
        this.mStopOnUnoad=tMainSec.getBoolean("StopCheckWhenChunkUnload",this.mStopOnUnoad);
        for(String sStr : tMainSec.getStringList("SkipBlocks")){
            Material tMate=ItemManager.getMaterial(sStr);
            if(tMate==null){
                Log.warn("配置项 "+tMainSec.getCurrentPath()+" 中配置的 "+sStr+" 物品不存在");
            }else if(!tMate.isBlock()){
                Log.warn("配置项 "+tMainSec.getCurrentPath()+" 中配置的 "+sStr+" 不是方块");
            }else{
                this.mSkipMates.add(tMate.getId());
            }
        }
        for(Material sMate : this.mPlugin.getConfigManager().mNoAirBlocks){
            this.mSkipMates.add(sMate.getId());
        }
    }

    @Override
    public void disable(){
        this.mThreadPool.shutdownNow();
    }

    public ItemCheck getItemCheckMan(){
        if(this.mCheckMan==null){
            this.mCheckMan=this.mPlugin.getManager(ItemCheck.class);
        }
        return this.mCheckMan;
    }

    public ItemManager getItemManager(){
        if(this.mItemMan==null){
            this.mItemMan=this.mPlugin.getManager(ItemManager.class);
        }
        return this.mItemMan;
    }

    private static long getChunkKey(Chunk pChunk){
        long tKey=pChunk.getX();
        return (tKey<<32)+pChunk.getZ();
    }

    protected void addCheckChunk(Chunk pChunk){
        ChunkCheckTask tTask=new ChunkCheckTask(pChunk,this);
        this.mDoingTasks.put(ChunkListener.getChunkKey(pChunk),tTask);
        this.mThreadPool.submit(tTask);
    }

    protected void removeCheckChunk(Chunk pChunk){
        ChunkCheckTask tTask=this.mDoingTasks.remove(ChunkListener.getChunkKey(pChunk));
        if(tTask!=null)
            tTask.setCancel();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent pEvent){
        if(this.mEnableCheck){
            this.addCheckChunk(pEvent.getChunk());
        }
    }

    @EventHandler
    public void onChunkUnLoad(ChunkUnloadEvent pEvent){
        if(this.mStopOnUnoad){
            this.removeCheckChunk(pEvent.getChunk());
        }
    }
}
