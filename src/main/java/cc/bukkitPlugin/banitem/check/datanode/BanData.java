package cc.bukkitPlugin.banitem.check.datanode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.banitem.manager.PermissionMan;
import cc.bukkitPlugin.banitem.util.ResultObj;
import cc.bukkitPlugin.commons.Log;
import cc.commons.commentedyaml.CommentedSection;
import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;

public class BanData implements Cloneable{

    public static final String SEC_CONFISCATE="Confiscate";
    public static final String SEC_REASON="Reason";
    public static final String SEC_Flag="Flags";

    public static String mDefaultReason="该物品已经被禁用";
    public static boolean mDefaultConfiscate=true;
    public static final Set<Flag> mDefaultFlags=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(Flag.values())));
    /** 默认样式 */
    private static BanData mRoot=new BanData(){

        @Override
        public String getReason(){
            return BanData.mDefaultReason;
        }

        @Override
        public boolean isConfiscate(){
            return BanData.mDefaultConfiscate;
        }

        @Override
        public Set<Flag> getFlags(){
            return BanData.mDefaultFlags;
        }

        @Override
        public int getFlagValue(){
            return Flag.getFullFlagValue();
        }

        @Override
        public BanData getParent(){
            return null;
        }

    };

    /** 禁用原因 */
    public String mReason=null;
    /** 是否没收 */
    public Boolean mConfiscate=null;
    /** 禁用的权限 */
    public Set<Flag> mFlags=null;
    /** 根据禁用的权限计算的值 */
    private int mFlagValues=0;
    /** 父值 */
    private BanData mParent=null;

    static{
        mRoot.mReason="该物品已经被禁用";
        mRoot.setFlags(Arrays.asList(Flag.values()));
        mRoot.mConfiscate=true;
    }

    @Override
    protected BanData clone(){
        try{
            BanData tClone=(BanData)super.clone();
            tClone.setConfiscate(this.isConfiscate());
            tClone.setReason(this.getReason());
            tClone.mFlags=new HashSet<>();
            tClone.setFlags(getFlags());
            return tClone;
        }catch(CloneNotSupportedException e){
            Log.severe(e);
            return null;
        }
    }

    /**
     * 载入数据
     * 
     * @param pSender
     *            请求发起者
     * @param pSection
     *            此配置的节点
     */
    public boolean load(CommandSender pSender,CommentedSection pSection){
        this.mConfiscate=pSection.getBoolean(SEC_CONFISCATE,null);
        this.mReason=Log.color(pSection.getString(SEC_REASON,null));

        String[] rawFlags=pSection.getString(SEC_Flag,"").split(",");
        HashSet<Flag> tFlags=new HashSet<>();
        for(String sRawFlag : rawFlags){
            sRawFlag=sRawFlag.trim();
            if(sRawFlag.isEmpty())
                continue;
            if(sRawFlag.equals("*")||sRawFlag.equalsIgnoreCase("all")||sRawFlag.equalsIgnoreCase("any")){
                tFlags.addAll(Arrays.asList(Flag.values()));
                break;
            }else{
                Flag tFlag=Flag.getFlag(sRawFlag);
                if(tFlag==null){
                    Log.warn(pSender,"配置项 "+pSection.getCurrentPath()+" 的Flag配置错误,未知的Flag名称["+sRawFlag+"]");
                    continue;
                }
                tFlags.add(tFlag);
            }
        }
        if(!tFlags.isEmpty()){
            this.setFlags(tFlags);
        }
        return true;
    }

    /**
     * 保存数据
     * 
     * @param pSender
     *            请求发起者
     * @param pSection
     *            此配置的节点
     */
    public boolean save(CommandSender pSender,CommentedSection pSection){
        pSection.set(SEC_CONFISCATE,this.mConfiscate);
        pSection.set(SEC_REASON,this.mReason);
        StringBuilder flagStr=new StringBuilder();
        if(CollUtil.isNotEmpty(this.mFlags)){
            for(Flag sFlag : this.mFlags){
                flagStr.append(',').append(sFlag.getName());
            }
            if(flagStr.length()!=0)
                flagStr.deleteCharAt(0);
        }
        if(flagStr.length()==0){
            pSection.set(SEC_Flag,null);
        }else{
            pSection.set(SEC_Flag,flagStr.toString());
        }
        return true;
    }

    @Override
    public boolean equals(Object pObj){
        return pObj!=null&&pObj.getClass()==this.getClass()&&this.hashCode()==pObj.hashCode();
    }

    @Override
    public int hashCode(){
        return this.toString().hashCode();
    }

    @Override
    public String toString(){
        return new StringBuilder().append(this.mReason).append('|').append(this.mFlagValues).append('|').append(this.mConfiscate).toString();
    }

    /** 返回父设置,如果父设置不存在,则返回默认设置 */
    public BanData getParent(){
        return this.mParent==null?BanData.mRoot:this.mParent;
    }

    public void setParent(BanData pData){
        BanData tNowParent=pData;
        while(tNowParent!=null&&tNowParent!=this){
            tNowParent=tNowParent.getParent();
        }
        if(tNowParent==null){
            this.mParent=pData;
        }
    }

    public String getReason(){
        return this.mReason==null?this.getParent().getReason():this.mReason;
    }

    public void setReason(String pReason){
        if(StringUtil.isNotEmpty(pReason)){
            this.mReason=pReason;
        }
    }

    /** 是否没收该物品 */
    public void setConfiscate(Boolean pConfiscate){
        this.mConfiscate=pConfiscate;
    }

    /** 是否没收该物品 */
    public boolean isConfiscate(){
        return this.mConfiscate==null?this.getParent().isConfiscate():this.mConfiscate;
    }

    /**
     * 添加一个Flag到当前子物品中
     * 
     * @return 如果之前未添加过,将返回true
     */
    public void addFlag(Flag pFlag){
        this.mFlagValues|=(1<<pFlag.ordinal());
        if(this.mFlags==null){
            this.mFlags=new HashSet<>();
        }
        this.mFlags.add(pFlag);
    }

    public void setFlags(Collection<Flag> pFlags){
        if(this.mFlags==pFlags)
            return;

        this.mFlagValues=0;
        if(this.mFlags!=null){
            this.mFlags.clear();
        }
        if(CollUtil.isNotEmpty(pFlags)){
            for(Flag sFlag : pFlags){
                this.addFlag(sFlag);
            }
        }
    }

    public Set<Flag> getFlags(){
        return this.mFlags==null?this.getParent().getFlags():this.mFlags;
    }

    /** 指定的Flag中是否存在至少一个Flag在该Damage中 */
    public boolean existAnyOneFlag(Flag...pFlags){
        if(CollUtil.isEmpty(pFlags))
            return false;

        int tFlagValue=0;
        for(Flag sFlag : pFlags){
            tFlagValue|=1<<sFlag.ordinal();
        }
        return (this.getFlagValue()&tFlagValue)!=0;
    }

    /** 指定的Flag中是否存在至少一个Flag在该Damage中 */
    public ArrayList<Flag> matchedFlags(Flag...pFlags){
        ArrayList<Flag> tMatchedFlags=new ArrayList<>();
        if(CollUtil.isNotEmpty(pFlags)){
            int tmpFlagValue=this.getFlagValue();
            for(Flag sFlag : pFlags){
                if((tmpFlagValue&(1<<sFlag.ordinal()))!=0)
                    tMatchedFlags.add(sFlag);
            }
        }
        return tMatchedFlags;
    }

    /**
     * 检查玩家是否拥有所有匹配到的Flag的权限
     * 
     * @param pPlayer
     *            玩家
     * @param pMate
     *            物品
     * @param pDamage
     *            物品子id
     * @param pNBTNode
     *            禁用配置中的NBT节点名字
     * @param pFlags
     *            进行匹配的集合
     * @return 是否有权限
     */
    public boolean hasMatchedFlagsPermission(Player pPlayer,Material pMate,Integer pDamage,Flag...pFlags){
        if(pPlayer==null)
            return false;
        if(CollUtil.isNotEmpty(pFlags)){
            PermissionMan tMan=BanItem.getInstance().getManager(PermissionMan.class);
            String tNBTNode=this instanceof NBTData?((NBTData)this).mSectionName:null;

            if(tMan.hasAllLowPermission(pPlayer,pMate,pDamage,tNBTNode))
                return true;

            for(Flag sFlag : pFlags){
                if((this.getFlagValue()&(1<<sFlag.ordinal()))!=0){
                    if(!tMan.hasHighPermission(pPlayer,sFlag)&&!tMan.hasLowPermission(pPlayer,pMate,pDamage,tNBTNode,sFlag))
                        return false;
                }
            }
        }
        return true;
    }

    public int getFlagValue(){
        return this.mFlags==null?this.getParent().getFlagValue():this.mFlagValues;
    }

    public boolean canMix(BanData pData){
        return this.getFlagValue()==pData.getFlagValue()&&(this.isConfiscate()==pData.isConfiscate());
    }

    public void readBaseInfo(ResultObj pData){
        this.setConfiscate(pData.mConfiscate);
        this.setReason(pData.mReason);
        this.setFlags(pData.mFlags);
    }

    /**
     * 写入基本信息到参数的BanData中
     */
    public void writeBaseInfo(BanData pData){
        pData.mConfiscate=this.mConfiscate;
        pData.mReason=this.mReason;
        pData.mFlags=this.mFlags==null?null:new HashSet<>(this.mFlags);
    }

}
