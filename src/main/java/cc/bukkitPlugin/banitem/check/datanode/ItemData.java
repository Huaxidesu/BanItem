package cc.bukkitPlugin.banitem.check.datanode;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import cc.bukkitPlugin.banitem.BanItem;
import cc.bukkitPlugin.banitem.api.Flag;
import cc.bukkitPlugin.commons.Log;
import cc.bukkitPlugin.commons.local.LocalLanguage;
import cc.commons.commentedyaml.CommentedSection;
import cc.commons.commentedyaml.CommentedValue;
import cc.commons.util.StringUtil;

public class ItemData extends BanData{

    public static final String SEC_ID="CurrentId";
    public static final String SEC_NAME="CurrentName";
    public static final String mDamageSectionPrefix="damage@";

    public final Material mMaterial;
    /** 所有被ban的子id,Empty代表所有 */
    public LinkedHashMap<Integer,DamageData> mDamages=new LinkedHashMap<>();
    private boolean mSimpleNode=false;

    /**
     * 构造一个材料子id集合,其中节点类型为复杂节点
     * 
     * @param pMaterial
     *            材料
     */
    public ItemData(Material pMaterial){
        this(pMaterial,false);
    }

    /**
     * 构造一个材料子id集合
     * 
     * @param pMaterial
     *            材料
     * @param pSimpleNode
     *            是否是简单节点类型
     */
    public ItemData(Material pMaterial,boolean pSimpleNode){
        this.mMaterial=pMaterial;
        this.mSimpleNode=pSimpleNode;
    }

    /**
     * 根据Damage获取DamageData
     * <p>
     * 如果对应的DamageData不存在,将返回-1对应的DamageData(存在的情况下)
     * </p>
     * 
     * @param pDamage
     *            damage
     * @return DamageData或null
     */
    public DamageData getByDamage(int pDamage){
        DamageData tData=this.mDamages.get(pDamage);
        if(tData==null&&pDamage!=-1){
            tData=this.mDamages.get(-1);
        }
        return tData;
    }

    /**
     * 添加默认配置
     */
    public void applyDefault(){
        if(!this.isSimpleNode()){
            this.setReason(getReason());
            this.setConfiscate(isConfiscate());
        }
    }

    public void mix(ItemData pData){
        if(pData==null||pData.mMaterial!=this.mMaterial||(pData.mSimpleNode!=this.mSimpleNode||pData==this))
            return;

        if(this.mDamages.isEmpty()){
            return;
        }else if(pData.mDamages.isEmpty()){
            this.mDamages.clear();
        }else{
            for(DamageData sData : pData.mDamages.values()){
                sData=sData.clone();
                DamageData tData=this.mDamages.get(sData.mValue);
                if(tData!=null){
                    tData.mix(sData);
                    sData=tData;
                }
                this.add(sData.clone());
            }
        }
    }

    public boolean shouldCheck(int pDamage){
        return this.mDamages.isEmpty()||this.mDamages.containsKey(-1)||this.mDamages.containsKey(pDamage);
    }

    @Override
    public boolean load(CommandSender pSender,CommentedSection pSection){
        if(!this.isSimpleNode()){
            super.load(pSender,pSection);
            applyDefault();
            if(this.getFlagValue()==Flag.getFullFlagValue()){
                pSection.remove(SEC_Flag); // 移除全权限节点
            }
        }

        this.mDamages.clear();
        for(Map.Entry<String,CommentedValue> sEntry : pSection.values().entrySet()){
            if((!sEntry.getKey().startsWith(ItemData.mDamageSectionPrefix)))
                continue;

            int tDamage=-1;
            try{
                String tMetaStr=sEntry.getKey().split("@",2)[1].trim();
                if(tMetaStr.equals("*")){
                    tDamage=-1;
                }else{
                    tDamage=Integer.parseInt(tMetaStr);
                }
            }catch(ArrayIndexOutOfBoundsException ignore){
                continue;
            }catch(NumberFormatException exp){
                Log.warn(pSender,"配置项 "+pSection.getCurrentPath()+"的damage名称 "+sEntry.getKey()+" 格式错误,应为 damage@数字");
                continue;
            }
            DamageData tData=new DamageData(tDamage);
            if(this.isSimpleNode()){
                this.add(tData);
            }else if(sEntry.getValue().getValue() instanceof CommentedSection){
                if(tData.load(pSender,(CommentedSection)sEntry.getValue().getValue())){
                    this.add(tData);
                }
            }
        }
        return true;
    }

    @Override
    public boolean save(CommandSender pSender,CommentedSection pSection){
        if(!this.isSimpleNode()){
            applyDefault();
            super.save(pSender,pSection);
            if(this.getFlagValue()==Flag.getFullFlagValue()){
                pSection.remove(SEC_Flag); // 移除全权限节点
            }
        }

        LocalLanguage<?> tLanMan=LocalLanguage.getInstance(BanItem.getInstance());
        pSection.set(SEC_ID,this.mMaterial.getId());
        Map<String,CommentedValue> tSecValues=pSection.values();
        HashSet<String> tOldKeys=new HashSet<>(tSecValues.keySet());
        for(DamageData sData : this.mDamages.values()){
            String tDamageKey=ItemData.mDamageSectionPrefix+sData.mValue;
            tOldKeys.remove(tDamageKey);

            if(!this.isSimpleNode()){
                CommentedSection tSec=pSection.getOrCreateSection(tDamageKey);
                if(!tSec.contains(SEC_NAME))
                    tSec.set(SEC_NAME,StringUtil.fixToPrintable(tLanMan.getName(new ItemStack(this.mMaterial,1,(short)sData.mValue))));

                if(!sData.save(pSender,tSec)){
                    pSection.remove(tDamageKey); //保存失败或者错误,移除
                    continue;
                }
            }else{
                CommentedValue tValue=pSection.removeCommentedValue(tDamageKey);
                if(tValue==null){
                    pSection.set(tDamageKey,tLanMan.getName(new ItemStack(this.mMaterial,1,(short)sData.mValue)));
                }else{
                    pSection.set(tDamageKey,tValue);
                    if(tValue.hasComments())
                        pSection.setComments(tDamageKey,tValue.getComments());
                }
            }
        }
        for(String sOldKey : tOldKeys){
            if(sOldKey.startsWith(mDamageSectionPrefix)){
                pSection.remove(sOldKey);
            }
        }
        return true;
    }

    @Override
    public ItemData clone(){
        ItemData tClone=(ItemData)super.clone();
        tClone.mDamages=new LinkedHashMap<>();
        for(Map.Entry<Integer,DamageData> sEntry : this.mDamages.entrySet()){
            tClone.add(sEntry.getValue().clone());
        }
        return tClone;
    }

    /**
     * 添加一个Damage到Damage列表
     * <p>
     * 如果列表中存在同一个值的Damage,将会尝试合并他们<br />
     * </p>
     * 
     * @param pDamage
     *            要添加的Damage
     */
    public void add(DamageData pDamage){
        if(pDamage==null)
            return;

        pDamage.setParent(this);
        DamageData tDamage=this.mDamages.put(Integer.valueOf(pDamage.mValue),pDamage);
        if(tDamage!=null){ // damage已经存在,合并
            if(tDamage==pDamage)
                return;
            pDamage.addAll(tDamage.mTypeNBT.keySet());
        }
    }

    public void addAll(Collection<DamageData> pDatas){
        for(DamageData sData : pDatas)
            this.add(sData);
    }

    /** 是否是简单物品类型 */
    public boolean isSimpleNode(){
        return this.mSimpleNode;
    }

    /** 设置该节点为简单物品类型 */
    public void setSimple(boolean pSimpleNode){
        this.mSimpleNode=pSimpleNode;
    }

    @Override
    public void writeBaseInfo(BanData pData){
        pData.mConfiscate=isConfiscate();
        pData.mReason=getReason();
        pData.mFlags=this.mFlags==null?null:new HashSet<>(this.mFlags);
    }
}
