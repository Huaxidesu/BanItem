package cc.bukkitPlugin.banitem.util;

import java.util.HashSet;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;

import cc.bukkitPlugin.banitem.CFG;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.commons.Log;
import cc.commons.util.CollUtil;

public class ResultObj{

    public static final char LINE='>';

    /** 要操作的物品 */
    public Material mItem=null;
    /** 要操作的物品的子id,默认为null代表全部 */
    public Integer mDamage=null;
    /** Flag集合,默认为null */
    public HashSet<Flag> mFlags=null;
    /** 是否没收,默认为null */
    public Boolean mConfiscate=null;
    /** NBT节点名 */
    public String mNBTLabel=null;
    /** NBT节点的值 */
    public String mNBTValue=null;
    /** 默认的NBT节点的值 */
    public String mDefNBTValue=null;
    /** 在哪个世界,默认为null */
    public NoCaseKey mWorld=null;
    /** 物品被加入列表的原因 */
    public String mReason=null;

    /**
     * 将CmdParam中的内容以消息的形式发送给玩家
     * 
     * @param pSender
     */
    public void sendInfo(CommandSender pSender){
        this.sendInfo(pSender,CFG.cfg_color+"  "+ResultObj.LINE);
    }

    /**
     * 将CmdParam中的内容以消息的形式发送给玩家
     * 
     * @param pPrefix
     *            消息前缀
     */
    public void sendInfo(CommandSender pSender,String pPrefix){
        if(mItem==null)
            return;
        if(pPrefix==null)
            pPrefix="";
        Log.send(pSender,pPrefix+this.mItem.name()+"("+this.mItem.getId()+")");
        if(this.mDamage==null){
            logBaseInfo(pSender,pPrefix+"  ");
        }else{
            Log.send(pSender,pPrefix+"  damage@"+mDamage+":");
            if(this.mNBTLabel==null){
                logBaseInfo(pSender,pPrefix+"    ");
            }else{
                Log.send(pSender,pPrefix+"    nbt:");
                logBaseInfo(pSender,pPrefix+"      ");
                Log.send(pSender,pPrefix+"      "+this.mNBTLabel+":"+(this.mNBTValue==null?"":this.mNBTValue));
            }
        }
    }

    private void logBaseInfo(CommandSender pSender,String pPrefix){
        if(this.mConfiscate!=null)
            Log.send(pSender,pPrefix+"Confiscate: "+this.mConfiscate);
        if(this.mReason!=null)
            Log.send(pSender,pPrefix+"Reason: "+this.mReason);
        if(CollUtil.isNotEmpty(this.mFlags)){
            StringBuilder tSB=new StringBuilder();
            for(Flag sFlag : this.mFlags)
                tSB.append(',').append(sFlag.getName());
            Log.send(pSender,pPrefix+"Flags: "+tSB.deleteCharAt(0).toString());
        }
    }
}
