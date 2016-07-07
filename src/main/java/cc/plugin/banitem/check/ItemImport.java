package cc.plugin.banitem.check;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;

import org.apache.commons.lang.Validate;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.core.BanItemEnume.ListType;
import cc.util.banitem.config.CommentedYamlConfig;

public class ItemImport{

    private static final char reChar='$';
    private static final String ID_NODE="CurrentId";
    
    private BanItem mPlugin;

    public ItemImport(BanItem pPlugin){
        this.mPlugin=pPlugin;
    }

    /**
     * 从指定的短文件名载入物品
     * @param pFileName 文件相对路径
     * @param pListType 物品类型
     * @return 载入的物品列表,如果载入失败,将返回null
     */
    public HashMap<Material,DamageList> getItem(String pFileName,ListType pListType){
        Validate.notNull(pFileName,"文件名不能为空");

        File loadFile=new File(this.mPlugin.getDataFolder(),pFileName);
        CommentedYamlConfig tConfig=new CommentedYamlConfig();
        if(!tConfig.loadFromFile(loadFile)){
            this.mPlugin.warn(pListType.getName()+"载入失败");
            return null;
        }
        HashMap<Material,DamageList> items=new HashMap<>();
        for(String itemkey : tConfig.getKeys(false)){
            ConfigurationSection itemSec=tConfig.getConfigurationSection(itemkey);
            Material material=ItemImport.getMaterial(itemkey);
            if(material==null){
                this.mPlugin.warn("配置项: "+itemkey+"物品不存在,将会在下次保存时移除");
                continue;
            }
            if(itemSec==null) continue;
            DamageList damages=items.get(material);
            if(damages==null){
                damages=new DamageList(material);
                items.put(material,damages);
            }
            for(String skeyDamage : itemSec.getKeys(false)){
                if(skeyDamage.equalsIgnoreCase(ID_NODE)) continue;
                short damageValue=-1;
                if(!skeyDamage.matches("((?i)damage)@-?\\d+")){
                    this.mPlugin.warn("配置项: "+itemkey+": "+skeyDamage+"格式错误,应为[damage@数字],其中数字必须为short类型");
                    continue;
                }
                try{
                    damageValue=Short.parseShort(skeyDamage.substring(7));
                }catch(NumberFormatException nfexp){
                    this.mPlugin.warn("配置项: "+itemkey+": "+skeyDamage+"格式错误,应为[damage@数字],其中数字必须为short类型");
                    continue;
                }
                Damage tDamage=new Damage(damageValue,pListType);
                damages.add(tDamage);
                ConfigurationSection damageSec=itemSec.getConfigurationSection(skeyDamage);
                if(damageSec==null) continue;   //damage节点下无任何值
                tDamage.setReason(damageSec.getString("reason"));
                ConfigurationSection nbtSecs=damageSec.getConfigurationSection("nbt");
                if(nbtSecs==null) continue;     //不存在NBT限制
                for(String nbtkey : nbtSecs.getKeys(false)){
                    ArrayList<String> nbtvaluelist=(ArrayList<String>)nbtSecs.getStringList(nbtkey);
                    if(nbtvaluelist.size()==0){
                        nbtSecs.set(nbtkey,null);
                        this.mPlugin.warn("配置项: "+itemkey+": "+skeyDamage+": "+nbtkey+"下没有任何值,已移除");
                        continue;
                    }
                    tDamage.putNBTValues(nbtkey.replace(reChar,'.'),nbtvaluelist);
                }
            }
        }
        return items;
    }
    
    /**
     * 从指定的字符串数组载入物品
     * <p>此函数只用于配置文件升级时使用</p>
     * @param itemList 字符串数组
     * @return 载入的物品
     */
    @Deprecated
    public HashMap<Material,DamageList> getSimpleItem(List<String> itemList){
        HashMap<Material,DamageList> items=new HashMap<>();
        if(itemList==null) return items;
        for(String strItem : itemList){
            String args[]=strItem.split(":");
            Material material=ItemImport.getMaterial(args[0]);
            if(material==null){
                this.mPlugin.warn("配置项: "+strItem+"物品不存在,将会在下次保存时移除");
                continue;
            }
            short damageValue=-1;
            if(args.length>1) try{
                damageValue=Short.parseShort(args[1]);
            }catch(NumberFormatException nfexp){}
            DamageList damages=items.get(material);
            if(damages==null){
                damages=new DamageList(material);
                items.put(material,damages);
            }
            damages.add(new Damage(damageValue,ListType.NBT));
        }
        return items;
    }
    
    /**
     * 将items中的数据保存到文件中
     * @param pFileName 要保存到的文件的短名字
     * @param items 要存入的数据
     * @return 是否保存成功
     */
    public boolean putItem(String pFileName,HashMap<Material,DamageList> items){
        Validate.notNull(pFileName,"保存禁用物品数据的短文件名不能为null");
        if(items==null) return false;
        File loadFile=new File(this.mPlugin.getDataFolder(),pFileName);
        CommentedYamlConfig tConfig=new CommentedYamlConfig();
        for(Iterator<Entry<Material,DamageList>> it=items.entrySet().iterator();it.hasNext();){
            Entry<Material,DamageList> entry=it.next();
            if(entry.getValue().isEmpty()){     //不存在任何子id
                it.remove();
                continue;
            }
            String itemname=entry.getKey().name();
            ConfigurationSection itemsec=tConfig.createSection(itemname);
            itemsec.set(ID_NODE,entry.getKey().getId());
            for(Damage sDamage : entry.getValue().values()){
                ConfigurationSection damageSec=itemsec.createSection("damage@"+sDamage.mValue);
                if(sDamage.isSimpleNode()) continue;
                damageSec.set("reason",sDamage.getReason());
                ConfigurationSection NBTSec=damageSec.createSection("nbt");
                for(String nbt : sDamage.getNBTLabelSet())
                    NBTSec.set(nbt.replace('.',reChar),sDamage.getNBTValues(nbt));
            }
        }
        tConfig.saveToFile(loadFile);
        return true;
    }
    
    /**
     * 依照输入的字符串获得Material
     * <p>
     * 默认先以文本的形式转换字符串为Material,如果Material为null或者为Material.Air,则
     * 尝试将文本转换为数字并使用Material.getMaterial(int)的方法获取Material,如果都为
     * null或者Material.Air,那么返回null
     * </p>
     * @param value 要转换的字符串
     * @return 转换后的 Material
     */
    private static Material getMaterial(String value){
        Material material=Material.getMaterial(value);
        if(material!=null&&material!=Material.AIR) return material;
        try{
            int key=Integer.parseInt(value);
            material=Material.getMaterial(key);
        }catch(NumberFormatException nbfexp){
            return null;
        }
        if(material==null||material==Material.AIR){
            return null;
        }else return material;
    }

}
