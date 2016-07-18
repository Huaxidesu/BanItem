package cc.util.banitem.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.regex.Pattern;

import org.apache.commons.lang.Validate;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConstructor;
import org.bukkit.configuration.file.YamlRepresenter;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

import cc.util.banitem.FBukkit;

/**
 * 支持注释的Yaml文件配置管理器
 * @author 聪聪
 *
 */
public class CommentedYamlConfig extends CommentedConfiguration{

    protected static final String BLANK_CONFIG="{}\n";
    protected final static Pattern CFG_NODE=Pattern.compile("^([ ]*)(?!- | |#)(.*?)(?=:):( .*)?$");
    protected final static Pattern CFG_VALUE=Pattern.compile("^([ ]*)- (.*?)$");
    protected final static Pattern COMMENT=Pattern.compile("^([ ]*)# ?(.*?)$");
    protected final Yaml yaml;
    protected final DumperOptions dumpOptions;
    
    /**
     * 使用指定的消息前缀实例化配置管理器
     * @param pLogPrefix 错误消息前缀
     */
    public CommentedYamlConfig(){
        this.dumpOptions=new DumperOptions();
        this.dumpOptions.setIndent(2);
        this.dumpOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        this.dumpOptions.setAllowUnicode(true);
        if(!this.dumpOptions.isAllowUnicode()){
            Class<DumperOptions> clazz=DumperOptions.class;
            try{
                Field field=clazz.getDeclaredField("allowUnicode");
                field.setAccessible(true);
                field.setBoolean(dumpOptions,true);
            }catch(Exception exp){
                this.log("错误,无法设置文件存储为unicode编码",exp);
            }
        }
        Representer yamlRepresenter=new YamlRepresenter();
        yamlRepresenter.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        this.yaml=new Yaml(new YamlConstructor(),yamlRepresenter,dumpOptions);
    }

    /**
     * 在发生异常时用于输出调试信息,或输出警告信息到控制台
     * @param level 错误等级
     * @param msg 错误的提示消息
     * @param thrown 要抛出的异常
     */
    private void log(String msg,Throwable thrown){
        FBukkit.severe(msg,thrown);
    }

    @Override
    public void addDefault(String path,Object value){
        if(this.get(path)==null) this.set(path,value);
        super.addDefault(path,value);
    }

    /**
     * 将从字符串生成的配置节点数据格式化复制到本实例中
     * @param input 格式化后的数据
     * @param section 本实例,用于递归
     */
    protected void convertMapsToSections(Map<?,?> input,CommentedSection section){
        if(input==null) return;
        for(Map.Entry<?,?> entry : input.entrySet()){
            String key=entry.getKey().toString();
            Object value=entry.getValue();
            if((value instanceof Map))
                convertMapsToSections((Map<?,?>)value,section.createSection(key));
            else section.set(key,value);
        }
    }

    /**
     * 保存当前配置内存中的数据为字符串
     */
    public String saveToString(){
        String dump=this.yaml.dump(this.getValues(false));
        if(dump.equals(BLANK_CONFIG)) return "";
        //else return dump;
        else return Composer.putCommentToString(this,dump);
    }

    /**
     * 保存指定的数据到指定的文件,如果文件不存在将会自动创建
     * <p>保存数据过程中的任何错误都会被记录到控制台然后忽视</p>
     * @param pFile 指定的文件
     * @return 是否保存成功
     */
    public boolean saveToFile(File pFile){
        Validate.notNull(pFile,"配置文件不能为null");
        FileOutputStream output=null;
        try{
            this.tryCreateFile(pFile);
            output=new FileOutputStream(pFile,false);
            output.write(this.saveToString().getBytes("UTF-8"));
        }catch(FileNotFoundException ex){
            this.log("未找到文件["+pFile+"]",ex);
            return false;
        }catch(IOException ex){
            this.log("无法保存文件["+pFile+"]",ex);
            return false;
        }finally{
            if(output!=null) try{
                output.close();
            }catch(IOException exp){}
        }
        return true;
    }

    /**
     * 从字符串中载入配置
     */
    public void loadFromString(String pContents) throws InvalidConfigurationException{
        Validate.notNull(pContents,"字符串不能为null");
        Map<?,?> input=null;
        try{
            input=(Map<?,?>)this.yaml.load(pContents);
        }catch(YAMLException e){
            throw new InvalidConfigurationException(e);
        }catch(ClassCastException e){
            throw new InvalidConfigurationException("配置文件顶级节点不是Map");
        }
        this.clear();
        this.convertMapsToSections(input,this);
        Composer.collectCommentFromString(this,pContents);
    }

    /**
     * 从给定的文件路径中载入数据
     * <p>
     * 如果文件不存在将会自动创建<br />
     * 载入配置文件过程中的任何错误都会被记录到控制台然后忽视<br />
     * 如果载入失败,配置管理器内容将不变<br />
     * 编码默认使用 UTF-8
     * <p>
     *
     *@return 是否载入成功
     * @param pFilename 输入的文件路径
     * @throws NullPointerException 如果文件名为空
     */
    public boolean loadFromFile(String pFilename){
        Validate.notNull(pFilename,"文件名不能为null");
        return this.loadFromFile(new File(pFilename));
    }

    /**
     * 从给定的文件中载入数据
     * <p>
     * 如果文件不存在将会自动创建<br />
     * 载入配置文件过程中的任何错误都会被记录到控制台然后忽视<br />
     * 如果载入失败,配置管理器内容将不变<br />
     * 编码默认使用 UTF-8
     * <p>
     * 
     * @param pFile 输入文件
     * @return 是否成功加载
     * @throws IllegalArgumentException 如果文件为空
     */
    public boolean loadFromFile(File pFile){
        Validate.notNull(pFile,"文件不能为null");
        FileInputStream input=null;
        try{
            byte[] contents=new byte[(int)pFile.length()];
            if(!pFile.isFile()) this.tryCreateFile(pFile);
            input=new FileInputStream(pFile);
            input.read(contents);
            this.loadFromString(new String(contents,"UTF-8"));
        }catch(FileNotFoundException ex){
            this.log("无法找到文件["+pFile+"]",ex);
            return false;
        }catch(IOException ex){
            this.log("无法加载文件["+pFile+"]",ex);
            return false;
        }catch(InvalidConfigurationException ex){
            this.log("无法加载文件["+pFile+"],配置文件格式错误",ex);
            return false;
        }finally{
            if(input!=null) try{
                input.close();
            }catch(IOException exp){}
        }
        return true;
    }

    /**
     * 从给定的流中载入数据,流不会自动关闭
     * <p>
     * 如果文件不存在将会自动创建<br />
     * 载入配置文件过程中的任何错误都会被记录到控制台然后忽视<br />
     * 如果载入失败,配置管理器内容将不变<br />
     * 编码默认使用 UTF-8
     * <p>
     *
     * @param stream 输入的数据流
     * @return 是否载入成功
     * @throws IllegalArgumentException 如果输入流为空
     */
    public boolean loadFromStream(InputStream stream){
        Validate.notNull(stream,"输入流不能为空");
        try{
            byte[] contents=new byte[stream.available()];
            this.loadFromString(new String(contents,"UTF-8"));
        }catch(IOException ex){
            this.log("无法从输入流加载配置",ex);
            return false;
        }catch(InvalidConfigurationException ex){
            this.log("无法从输入流加载配置",ex);
            return false;
        }
        return true;
    }

    /**
     * 创建一个新文件<br/>
     * 如果文件已经存在,将什么都不干
     * @param pFile 文件
     * @throws IOException 创建文件时发生错误
     */
    protected void tryCreateFile(File pFile) throws IOException{
        Validate.notNull(pFile,"配置文件不能为null");
        if(pFile.exists()&&pFile.isFile()) return;
        if(!pFile.getParentFile().isDirectory()) pFile.getParentFile().mkdirs();
        pFile.createNewFile();
    }

    /**
     * 设置Yaml文件单极的空格缩进个数
     * @param pIndent 缩进
     */
    public void setIndent(int pIndent){
        this.dumpOptions.setIndent(pIndent);
    }

    /**
     * 获取Yaml文件单极的空格缩进个数
     * @param pIndent 缩进
     */
    public int getIndent(){
        return this.dumpOptions.getIndent();
    }

    /**
     * 清空配置管理器
     */
    public void clear(){
        this.map.clear();
        if(this.mDefaults!=null)
            this.mDefaults.map.clear();
    }
    
}
