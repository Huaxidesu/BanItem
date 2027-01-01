package cc.bukkitPlugin.banitem.manager;

import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * 一次方块没收的不可变快照。
 * <p>
 * 方块移除后会变成空气，名称、数据值与位置必须在移除前捕获。播报也只使用这里的快照，
 * 不读取触发玩家或其他方块的位置。
 * </p>
 */
public final class BlockSeizure{

    private final String mPlayerName;
    private final String mWorldName;
    private final int mX;
    private final int mY;
    private final int mZ;
    private final String mBlockName;
    private final String mReason;

    public BlockSeizure(String pPlayerName,String pWorldName,int pX,int pY,int pZ,String pBlockName,String pReason){
        this.mPlayerName=nonNull(pPlayerName);
        this.mWorldName=nonNull(pWorldName);
        this.mX=pX;
        this.mY=pY;
        this.mZ=pZ;
        this.mBlockName=nonNull(pBlockName);
        this.mReason=nonNull(pReason);
    }

    /** 在移除方块前捕获触发者、目标方块、显示名与命中理由；任一必要对象缺失时返回 null。 */
    public static BlockSeizure capture(Player pPlayer,Block pBlock,String pReason){
        if(pPlayer==null||pBlock==null)
            return null;
        String tWorld=pBlock.getWorld()==null?"":pBlock.getWorld().getName();
        return new BlockSeizure(pPlayer.getName(),tWorld,pBlock.getX(),pBlock.getY(),pBlock.getZ(),
                SeizureMan.getBlockName(pBlock.getType(),pBlock.getData()),pReason);
    }

    /** 供播报正文、围观命令与悬浮提示使用的独立占位符集合。 */
    public Map<String,String> newPlaceholders(){
        Map<String,String> tPlaceholders=new LinkedHashMap<>();
        tPlaceholders.put("player",this.mPlayerName);
        tPlaceholders.put("world",this.mWorldName);
        tPlaceholders.put("x",String.valueOf(this.mX));
        tPlaceholders.put("y",String.valueOf(this.mY));
        tPlaceholders.put("z",String.valueOf(this.mZ));
        tPlaceholders.put("block",this.mBlockName);
        tPlaceholders.put("reason",this.mReason);
        return tPlaceholders;
    }

    public String getPlayerName(){ return this.mPlayerName; }
    public String getWorldName(){ return this.mWorldName; }
    public int getX(){ return this.mX; }
    public int getY(){ return this.mY; }
    public int getZ(){ return this.mZ; }
    public String getBlockName(){ return this.mBlockName; }
    public String getReason(){ return this.mReason; }

    private static String nonNull(String pValue){
        return pValue==null?"":pValue;
    }
}
