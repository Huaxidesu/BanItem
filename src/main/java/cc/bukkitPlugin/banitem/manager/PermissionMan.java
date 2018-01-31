package cc.bukkitPlugin.banitem.manager;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.plugin.manager.AManager;
import cc.bukkitPlugin.commons.plugin.manager.fileManager.IConfigModel;
import cc.bukkitPlugin.commons.util.BukkitUtil;
import cc.commons.commentedyaml.CommentedYamlConfig;
import cc.commons.util.StringUtil;

public class PermissionMan extends AManager<BanItem> implements IConfigModel{

    private boolean mCheckItemId=false;
    private boolean mCheckItemDamage=false;

    public PermissionMan(BanItem pPlugin){
        super(pPlugin);
        this.mPlugin.getConfigManager().registerConfigModel(this);
    }

    @Override
    public void addDefaults(CommentedYamlConfig pConfig){
        pConfig.addDefault("Permission.CheckItemId",this.mCheckItemId,"是否启用物品ID权限支持","未启用之前只有BanItem.bypass.use这样是最细的权限","启用之后可以更细分到BanItem.bypass.use.54的权限");
        pConfig.addDefault("Permission.CheckItemDamage",this.mCheckItemDamage,"是否启用物品子ID权限支持,必须先启用CheckItemId","启用之后可以更细分到BanItem.bypass.use.54@1的权限");
    }

    @Override
    public void setConfig(CommandSender pSender,CommentedYamlConfig pConfig){
        this.mCheckItemId=pConfig.getBoolean("Permission.CheckItemId",this.mCheckItemId);
        this.mCheckItemDamage=pConfig.getBoolean("Permission.CheckItemDamage",this.mCheckItemDamage);
        Log.info(pSender,">是否启用物品ID权限: "+this.mCheckItemId);
        Log.info(pSender,">是否启用物品子ID权限: "+this.mCheckItemDamage);
    }

    /**
     * 检查玩家是否拥有方块的指定权限的任一Flag权限
     * 
     * @param pPlayer
     *            玩家
     * @param pBlock
     *            方块
     * @param pNBTNode
     *            禁用配置的NBT节点名字,可以为null
     * @param pFlags
     *            检查的权限
     */
    public boolean hasPermission(Player pPlayer,Block pBlock,String pNBTNode,Flag...pFlags){
        if(pPlayer==null)
            return false;
        if(BukkitUtil.isValidBlock(pBlock))
            return true;

        if(this.hasHighPermission(pPlayer,pFlags))
            return true;
        return this.hasLowPermission(pPlayer,pBlock.getType(),0+pBlock.getData(),pNBTNode,pFlags);
    }

    /**
     * 检查玩家是否有使用物品的权限
     * 
     * @param pPlayer
     *            玩家
     * @param pItem
     *            物品
     * @param pNBTNode
     *            禁用配置的NBT节点名字,可以为null
     * @param pFlags
     *            检查的权限
     */
    public boolean hasPermission(Player pPlayer,ItemStack pItem,String pNBTNode,Flag...pFlags){
        if(pPlayer==null)
            return false;
        if(BukkitUtil.isValidItem(pItem))
            return true;

        if(this.hasHighPermission(pPlayer))
            return true;
        return this.hasLowPermission(pPlayer,pItem.getType(),0+pItem.getDurability(),pNBTNode,pFlags);
    }

    /**
     * 检查玩家是否拥有指定全部权限<br>
     * 如果pFlags的长度为0,则只检查是否拥有bypass权限
     * 
     * @param pPlayer
     *            玩家
     * @param pFlags
     *            权限
     */
    public boolean hasHighPermission(Player pPlayer,Flag...pFlags){
        // 全部免检查权限
        String node=this.mPlugin.getName()+".bypass";
        if(pPlayer.hasPermission(node))
            return true;

        if(pFlags==null||pFlags.length==0)
            return false;

        // 忽略Flag检查的权限
        for(Flag sFlag : pFlags){
            node+="."+sFlag.getName();
            if(!pPlayer.hasPermission(node))
                return false;
        }
        return true;
    }

    /**
     * 检查玩家是否拥有指定全部权限<br>
     * pFlags的长度至少需要1
     * 
     * @param pPlayer
     *            玩家
     * @param pTypeId
     *            物品类型Id
     * @param pDamage
     *            物品Damage
     * @param pNBTNode
     *            禁用配置的NBT节点名字,可以为null
     * @param pFlags
     *            权限
     */
    public boolean hasLowPermission(Player pPlayer,Material pType,Integer pDamage,String pNBTNode,Flag...pFlags){
        if(pFlags==null||pFlags.length==0)
            throw new IllegalArgumentException("需要至少一个权限");
        // 物品节点
        if(!this.mCheckItemId)
            return false;

        for(Flag sFlag : pFlags){
            boolean checked=false;
            for(String sTypeNames : new String[]{pType.name(),pType.getId()+""}){
                String tTypeNode=this.mPlugin.getName()+".bypass."+sFlag.getName()+"."+sTypeNames;
                if(checked=pPlayer.hasPermission(tTypeNode)){
                    break;
                }
                // 耐久节点
                if(!this.mCheckItemDamage||pDamage==null)
                    continue;

                boolean tHasNBTNode=StringUtil.isNotEmpty(pNBTNode);
                for(String sDamageName : new String[]{pDamage+"","*"}){
                    String tMateNode=tTypeNode+"@"+sDamageName;
                    if(checked=pPlayer.hasPermission(tMateNode)) break;
                    if(tHasNBTNode){
                        tMateNode+="@"+pNBTNode;
                        if(checked=pPlayer.hasPermission(tMateNode)) break;
                    }
                }
            }
            if(!checked)
                return false;
        }

        return true;
    }

    /**
     * 是否拥有部分权限节点的所有Flag权限
     * 
     * @param pPlayer
     *            玩家
     * @param pType
     *            物品
     * @param pDamage
     *            子id
     * @param pNBTNode
     *            禁用配置的NBT节点名字,可以为null
     * @return
     */
    public boolean hasAllLowPermission(Player pPlayer,Material pType,Integer pDamage,String pNBTNode){
        // 物品节点
        if(!this.mCheckItemId)
            return false;

        for(String sTypeNames : new String[]{pType.name(),pType.getId()+""}){
            String tTypeNode=this.mPlugin.getName()+".bypass.*."+sTypeNames;
            if(pPlayer.hasPermission(tTypeNode)){
                return true;
            }
            // 耐久节点
            if(!this.mCheckItemDamage||pDamage==null)
                continue;

            boolean tHasNBTNode=StringUtil.isNotEmpty(pNBTNode);
            for(String sDamageName : new String[]{pDamage+"","*"}){
                String tMateNode=tTypeNode+"@"+sDamageName;
                if(pPlayer.hasPermission(tMateNode)) return true;
                if(tHasNBTNode){
                    tMateNode+="@"+pNBTNode;
                    if(pPlayer.hasPermission(tMateNode)) return true;
                }
            }
        }
        return false;
    }
}
