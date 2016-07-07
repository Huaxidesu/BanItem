package cc.util.banitem.pluginmodel;


/**
 * 一个用于非重要实例对象在插件主配置重载后调用的接口
 * <p>
 * 如果实例没有变量存储,但又需要读取配置,可以集成该接口<br />
 * 该接口的对象的重载操作将在最后调用<br />
 * </p>
 * 
 * @author 聪聪
 *
 */
public interface INeedConfig{

    /**
     * 重载一个实例
     * 确保在重载了配置文件之后重载<br />
     * 最好只在此函数中做和配置变动相关的操作
     */
    public void setConfig();
    
}
