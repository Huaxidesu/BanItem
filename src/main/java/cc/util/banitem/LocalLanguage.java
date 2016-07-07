package cc.util.banitem;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.apache.commons.lang.StringUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import cc.util.banitem.pluginmodel.ABukkitPlugin;
import cc.util.banitem.pluginmodel.INeedClose;

public class LocalLanguage implements INeedClose{
    
    public static final Method method_NMSItemStack_getName;
    public static final Method method_NMSItemStack_getUnlocalizedName;
    
    private static Method method_LanguageRegistry_getStringLocalization;
    private static Class<?> clazz_SIDE;
    private static Object fieldvalue_SIDE_SERVER;
    
    private final static String en_US="en_US";
    
    protected final static boolean isFML;
    private static Object instance_LanguageRegistry;
    private static Map<String, Properties> modLanguageData;
    
    private static Properties en_USProp=null;
    private static String mNowLang="en_US";
    protected ABukkitPlugin mPlugin;
    
    static{
        //NMS ItemStck
        ItemStack tItem=new ItemStack(Material.STONE);
        Object tNMSItemStack_mcitem=ClassHelper.invokeStaticMethod(NMSHelper.method_CraftItemStack_asNMSCopy,tItem);
        //NMS ItemStack getName
        Object tObj_NBTTagCompound=ClassHelper.getInstance(NMSHelper.clazz_NBTTagCompound);
        Object tNBTTagCompound_displaye=ClassHelper.getInstance(NMSHelper.clazz_NBTTagCompound);
        String displayName="1234567890",unlocalStoneName="tile.stone";
        Object tNBTTagString_name=ClassHelper.getInstance(NMSHelper.clazz_NBTTagString,String.class,displayName);
        ClassHelper.invokeMethod(tNBTTagCompound_displaye,NMSHelper.method_NBTTagCompound_set,new Object[]{"Name",tNBTTagString_name});
        ClassHelper.invokeMethod(tObj_NBTTagCompound,NMSHelper.method_NBTTagCompound_set,new Object[]{"display",tNBTTagCompound_displaye});
        ClassHelper.setFieldValue(tNMSItemStack_mcitem,NMSHelper.field_NMSItemStack_tag,tObj_NBTTagCompound);
        ArrayList<Method> mayGetNameMethods=ClassHelper.getUnknowMethod(NMSHelper.clazz_NMSItemStack,String.class);
        int getNamePos=-1,getUnlocalNamePos=-1;
        for(int i=0;i<mayGetNameMethods.size();i++){
            String getStr=(String)ClassHelper.invokeMethod(tNMSItemStack_mcitem,mayGetNameMethods.get(i));
            //FBukkit.log("NMSItemStack方法返回值: "+getStr);
            if(getStr.equals(displayName)) getNamePos=i;
            if(getStr.startsWith(unlocalStoneName)) getUnlocalNamePos=i;
        }
        method_NMSItemStack_getName=mayGetNameMethods.get(getNamePos);
        method_NMSItemStack_getUnlocalizedName=mayGetNameMethods.get(getUnlocalNamePos);
        //NMS ItemStack getName-end
        
        isFML=ClassHelper.isClassLoaded("cpw.mods.fml.common.registry.LanguageRegistry");
        if(isFML){
            Class<?> cpwlang=ClassHelper.getClass("cpw.mods.fml.common.registry.LanguageRegistry");
            LocalLanguage.method_LanguageRegistry_getStringLocalization=ClassHelper.getMethod(cpwlang,"getStringLocalization",new Class[]{String.class,String.class});
            LocalLanguage.instance_LanguageRegistry=ClassHelper.invokeStaticMethod(cpwlang,"instance");
            LocalLanguage.modLanguageData=(Map<String,Properties>)ClassHelper.getFieldValue(LocalLanguage.instance_LanguageRegistry,"modLanguageData");
            
            LocalLanguage.clazz_SIDE=ClassHelper.getClass("cpw.mods.fml.relauncher.Side");
            LocalLanguage.fieldvalue_SIDE_SERVER=ClassHelper.getStaticFieldValue(clazz_SIDE,"SERVER");
        }
    }
    
    protected LocalLanguage(ABukkitPlugin pPlugin){
        this.mPlugin=pPlugin;
        this.mPlugin.registerCloseModel(this);
    }
    
    @Override
    public void disable(){
        this.setLang(LocalLanguage.en_US);
    }
    
    protected void setLang(String pLang){
        if(StringUtils.isEmpty(pLang)) return;
        if(pLang.equals(LocalLanguage.mNowLang)) return;
        this.mPlugin.debug("替换语言["+LocalLanguage.mNowLang+"]为"+"["+pLang+"]");
        LocalLanguage.mNowLang=pLang;
        //TODO 替换mod语言文件
        if(isFML){
            BufferedWriter bfw=null;
            File tempFile=new File(this.mPlugin.getDataFolder(),"temp/"+LocalLanguage.en_US+".lang");
            try{
                FileUtil.createNewFile(tempFile,true);
                bfw=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(tempFile,false),"UTF-8"));
                //Properties
                if(LocalLanguage.en_USProp==null){  //备份en_US
                    LocalLanguage.en_USProp=new Properties();
                    LocalLanguage.en_USProp.putAll(LocalLanguage.modLanguageData.get(LocalLanguage.en_US));
                }
                
                Properties targetLang=null;
                if(pLang.equals(LocalLanguage.en_US)) targetLang=LocalLanguage.en_USProp;
                else targetLang=LocalLanguage.modLanguageData.get(pLang);
                
                if(targetLang!=null){
                    for(Object sLangKey : targetLang.keySet()){
                        String tLangkey=sLangKey.toString();
                        bfw.write(String.format("%s=%s",tLangkey,targetLang.getProperty(tLangkey,tLangkey)));
                        bfw.newLine();
                    }
                }
                //
                Map<String,String> tExtraLang=this.getExtraLang();
                if(tExtraLang!=null&&!tExtraLang.isEmpty()){
                    for(Map.Entry<String,String> entry : tExtraLang.entrySet()){
                        bfw.write(String.format("%s=%s",entry.getKey(),entry.getValue()));
                        bfw.newLine();
                    }
                }
            }catch(IOException ioexp){
                this.mPlugin.severe("创建语言临时文件时发生了错误",ioexp);
            }finally{
                if(bfw!=null){
                    try{bfw.close();}catch(IOException e){}
                }
            }
            try{
                ClassHelper.invokeMethod(LocalLanguage.instance_LanguageRegistry,"searchDirForLanguages",new Class<?>[]{File.class,String.class,LocalLanguage.clazz_SIDE},new Object[]{tempFile.getParentFile(),"assets/./lang/",LocalLanguage.fieldvalue_SIDE_SERVER});
            }catch(Exception exp){
                this.mPlugin.severe("导入语言时发生了错误",exp);
            }
            if(!this.mPlugin.getConfigManager().isDebug())
                FileUtil.deleteFile(tempFile.getParentFile());
        }else{
            Class<?> clazz_LocaleLanguage=ClassHelper.getNMSClass("LocaleLanguage");
            Object tLocaleLanguage_instance=ClassHelper.getStaticFieldValue(clazz_LocaleLanguage,clazz_LocaleLanguage,-1).get(0);
            Map<Object,Object> tLang=ClassHelper.getFieldValue(tLocaleLanguage_instance,Map.class,-1).get(0);
            Map<String,String> tExtraLang=this.getExtraLang();
            if(tExtraLang!=null&&!tExtraLang.isEmpty()){
                tLang.putAll(tExtraLang);
            }
        }
    }
    
    /**
     * 在把翻译导入FML中时调用,此处可以设置翻译偏好
     * @param pExportTarget 输出流
     * @throws IOException
     */
    protected Map<String,String> getExtraLang(){
        return new HashMap<>();
    }
    
    /**
     * 物品在Lore中是否设置过名字
     */
    public boolean hasSetName(ItemStack pItem){
        if(pItem==null) return false;
        if(pItem.getItemMeta()==null) return false;
        return pItem.getItemMeta().hasDisplayName();
    }
    
    /**
     * 获取由物品ID格式化后的名字
     * <p>
     * 例如"MINECRAFT_DIRT"将会格式化未"Minecratf Dirt"
     * </p>
     */
    public String getIDFormatName(ItemStack pItem){
        if(pItem==null) return "";
        char[] tID=pItem.getType().name().toLowerCase().replace("_"," ").toCharArray();
        tID[0]=(char)(tID[0]&(0xDF));
        for(int i=0;i<tID.length;i++){
            if(tID[i]==' '&&i<tID.length-1){
                if(tID[i+1]<'a'||tID[i+1]>'z') continue;
                tID[i+1]=(char)(tID[i+1]&(0xDF));
                i++;
            }
        }
        return new String(tID);
    }
    
    public String getDisplayName(ItemStack pItem){
        if(pItem==null) return "";
        if(this.hasSetName(pItem))
            return pItem.getItemMeta().getDisplayName();
        
        Object NMSItemStack=ClassHelper.invokeStaticMethod(NMSHelper.method_CraftItemStack_asNMSCopy,pItem);
        if(NMSItemStack==null) return this.getIDFormatName(pItem);
        return (String)ClassHelper.invokeMethod(NMSItemStack,method_NMSItemStack_getName);
    }
    
    /**
     * 获取指定物品指定语言的翻译
     * <p>
     * 如果物品本身存在显示名字,将返回该名字
     * 如果指定的语言不存在,将返回英文
     * 如果指定的物品不在翻译列表,将返回物品材料名字
     * </p>
     * @param pItem 指定的物品
     * @param pLang 指定的语言
     * @return 物品显示名字
     */
    @Deprecated
    public String getDisplayName(ItemStack pItem,String pLang){
        if(pItem==null) return "";
        if(this.hasSetName(pItem))
            return pItem.getItemMeta().getDisplayName();
        String nowName=null;
        if(isFML){
            String unlocalName=this.getUnlocalizedName(pItem);
            nowName=this.getStringLocalization(this.getUnlocalizedName(pItem),pLang);
            if(StringUtils.isNotEmpty(nowName)) return nowName;
            nowName=this.getStringLocalization(unlocalName+".name",pLang);
            if(StringUtils.isNotEmpty(nowName)) return nowName;
        }
        return this.getDisplayName(pItem);
    }
    
    /**
     * 获取NMS物品未本地化时的语言key
     * @param pItemStack 物品
     * @return 物品语言key
     */
    @Deprecated
    public String getUnlocalizedName(ItemStack pItemStack){
        if(pItemStack==null) return "";
        Object NMSItemStack=ClassHelper.invokeStaticMethod(NMSHelper.method_CraftItemStack_asNMSCopy,pItemStack);
        if(NMSItemStack==null) return "";
        return (String)ClassHelper.invokeMethod(NMSItemStack,method_NMSItemStack_getUnlocalizedName);
    }
    
    @Deprecated
    private String getStringLocalization(String pKey,String pLang){
        return (String)ClassHelper.invokeMethod(LocalLanguage.instance_LanguageRegistry,method_LanguageRegistry_getStringLocalization,new Object[]{pKey,pLang});
    }

}
