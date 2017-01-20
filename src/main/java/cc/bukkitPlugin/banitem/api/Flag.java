package cc.bukkitPlugin.banitem.api;

import java.util.Collection;

import cc.bukkitPlugin.util.StringUtil;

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
            Flag.mFullFlagValue=1;
            for(Flag sFlag : Flag.values()){
                Flag.mFullFlagValue|=1<<sFlag.ordinal();
            }
        }
        return Flag.mFullFlagValue;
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
