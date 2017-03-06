package cc.bukkitPlugin.banitem.api;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;

import cc.commons.util.CollUtil;
import cc.commons.util.StringUtil;

public enum Flag{
    /**破坏方块*/
    BREAK("break"),
    /**背包物品,包括点击,craft*/
    CRAFT("craft"),
    /**物品丢弃权限*/
    DROP("drop"),
    /**手持物品切换*/
    HOLD("hold"),
    /**交互权限*/
    INTERACT("interact"),
    /**合成物品*/
    INV("inv"),
    /**放置方块*/
    PLACE("place"),
    /**捡起东西*/
    PICKUP("pickup"),
    /**右键物品*/
    USE("use"),
    /**在NBT中左右键*/
    USEINNBT("useinnbt");
    
    private static int mFullFlagValue;
    
    private final String mDisName;
    
    private Flag(String pDisName){
        this.mDisName=pDisName;
    }
    
    public String getName(){
        return this.mDisName;
    }

    public static int getFullFlagValue(){
        if(Flag.mFullFlagValue==0){
            Flag.mFullFlagValue=Flag.getFlagValue(Flag.values());
        }
        return Flag.mFullFlagValue;
    }
    
    /**根据提供的Flag值计算FlagValue*/
    public static int getFlagValue(Flag...pFlags){
        return Flag.getFlagValue(Arrays.asList(pFlags));
    }
    
    public static int getFlagValue(Collection<Flag> pFlags){
        int tFlagValue=0;
        if(CollUtil.isNotEmpty(pFlags)){
            for(Flag sFlag : pFlags){
                tFlagValue|=1<<sFlag.ordinal();
            }
        }
        return tFlagValue;
    }
    
    public static boolean isFullFlag(Collection<Flag> pFlags){
        if(pFlags==null||pFlags.size()!=Flag.values().length)
            return false;
        
        for(Flag sFlag : Flag.values()){
            if(!pFlags.contains(sFlag))
                return false;
        }
        
        return true;
    }
    
    /**
     * 从字符串中读取多个Flag,每个Flag用逗号分隔
     * <p>错误的Flag名,函数中不会报错</p>
     * @param pMulFlagStr           多个Flag连接的字符串
     * @return                      成功转换的Flag
     */
    public static HashSet<Flag> getMulFlags(String pMulFlagStr){
        HashSet<Flag> tFlags=new HashSet<>();
        if(!StringUtil.isBlank(pMulFlagStr)){
            for(String sFlagStr : StringUtil.splitNoEmpty(pMulFlagStr,',')){
                Flag tFlag=Flag.getFlag(sFlagStr.trim());
                if(tFlag!=null){
                    tFlags.add(tFlag);
                }
            }
        }
        return tFlags;
    }
    
    /**
     * 根据Flag名字获取Flag
     * @return                      成功转换的Flag或null
     */
    public static Flag getFlag(String pFlagName){
        if(StringUtil.isEmpty(pFlagName))
            return null;
        
        for(Flag sFlag : Flag.values()){
            if(sFlag.mDisName.equalsIgnoreCase(pFlagName))
                return sFlag;
        }
        
        return null;
    }
    
}
