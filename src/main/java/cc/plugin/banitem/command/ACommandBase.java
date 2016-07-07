package cc.plugin.banitem.command;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.apache.commons.lang.StringUtils;
import org.bukkit.command.CommandSender;

import cc.plugin.banitem.BanItem;
import cc.plugin.banitem.manager.PermissionMan;
import cc.util.banitem.Function;

/**
 * @author 聪聪
 *
 */
public abstract class ACommandBase{

    /**命令执行器*/
    protected CommandExc mExector;
    /**主插件*/
    protected BanItem mPlugin;
    /**主命令,包括斜杠*/
    protected String mMainCmdLabel;
    /**插件名,用于权限节点的生成*/
    protected String mPluginName;
    /**权限管理器*/
    protected PermissionMan mPermissionMan;

    public ACommandBase(CommandExc pExector){
        this.mExector=pExector;
        this.mPlugin=pExector.getlugin();
        this.mMainCmdLabel=pExector.getLabel();
        this.mPluginName=this.mPlugin.getPluginName();
        this.mPermissionMan=this.mPlugin.getPermissionManager();
    }

    /**
     * 给玩家发送一条消息
     * @return true 
     */
    public boolean send(CommandSender pSender,String pMsg){
        this.mPlugin.send(pSender,pMsg);
        return true;
    }

    /**
     * 给玩家发送多条消息
     * @return true 
     */
    public boolean send(CommandSender pSender,List<String> pMsgs){
        for(String sMsg : pMsgs)
            this.mPlugin.send(pSender,sMsg);
        return true;
    }

    /**
     * 翻译一个语言节点
     */
    public String C(String node){
        return this.mPlugin.getLangManager().getNode(node);
    }

    /**
     * 发送该命令的帮助到指定的用户
     * @param pSender 需要获取帮助的用户
     * @return 永远为true
     */
    public boolean help(CommandSender pSender){
        ArrayList<String> chelp=getHelp(pSender,false);
        if(chelp==null||chelp.isEmpty()){
            send(pSender,this.C("CmdUnknowCommand"));
        }else for(String ccc : chelp){
            send(pSender,ccc);
        }
        return true;
    }

    /**
     * 如果命令无法处理其子命令时调用,命令类名字的格式必须是Command***
     * <p>
     * 调用此函数的命令需要支持命令的子命令help<br />
     * 最好在子命令条数大于2条或者帮助行数>=4行数调用此函数
     * </p>
     * @param pSender 命令发送者
     * @param pLabel 未知的子命令标签,可以为null
     * @return true
     */
    public boolean unKnowChildCommand(CommandSender pSender,String pLabel){
        ArrayList<String> helpList=this.getHelp(pSender,false);
        if(helpList==null||helpList.isEmpty()) return send(pSender,this.C("CmdUnknowCommand"));
        String cmdLabel=this.getCommandLabel();
        if(pLabel==null) pLabel="";
        else pLabel="["+pLabel+"]";
        return send(pSender,C("CmdUnknowChildCommand")+pLabel+","+C("WordInput")+this.mMainCmdLabel+" "+cmdLabel+" help "+C("CmdGetHelp"));
    }

    /**给命令发送者发送无权限的消息*/
    public boolean noPermission(CommandSender pSender){
        return this.send(pSender,this.C("CmdNoPermitDoThisCommand"));
    }

    /**给命令发送者发送无控制台不允许使用该命令的消息*/
    public boolean consoleNotAllow(CommandSender pSender){
        return this.send(pSender,this.C("CmdConsoleNotAllow"));
    }
    
    /**
     * 获取该命令的标签
     * <p>
     * 默认使用类名第7位开始的小写字符串<br />
     * 如果类名不足七位,将截取全部的小写字符串
     * </p>
     */
    public String getCommandLabel(){
        String className=this.getClass().getSimpleName().toLowerCase();
        if(className.length()>7) return className.substring(7);
        else return className;
    }

    /**
     * 默认为空,请确保不为null
     */
    public ArrayList<String> getSubCommand(){
        return new ArrayList<>();
    }

    /**
     * 在按下Tab时,完成子命令提示
     * <p>
     * 此函数默认只处理子命令参数为1位的情况,如需处理多位,请重写方法
     * </p>
     * @param pSender Tab请求用户
     * @param pArgs 已有的参数
     */
    public ArrayList<String> onTabComplete(CommandSender pSender,String[] pArgs){
        if(pArgs==null||pArgs.length>1) return new ArrayList<>(); // 默认不处理两位以上代码

        ArrayList<String> subLabels=this.getSubCommand();
        if(pArgs.length==0||StringUtils.isEmpty(pArgs[0])) return subLabels;
        ArrayList<String> findTabs=new ArrayList<>();
        Collection<String> findLabels=Function.getSamePrefixIgnoreCase(subLabels,pArgs[0],true);
        if(findLabels.size()==0){
            String findLabel=Function.getIgnoreCase(subLabels,pArgs[0]);
            if(findLabel!=null){
                if(this.getMaxArgumentLength()>1) findTabs.add(findLabel+" ");
                else findTabs.add(findLabel);
            }
        }else if(findLabels.size()==1){
            String findLabel=findLabels.toArray()[0].toString();
            if(this.getMaxArgumentLength()>1) findTabs.add(findLabel+" ");
            else findTabs.add(findLabel);
        }else findTabs.addAll(findLabels);
        return findTabs;
    }

    /**
     * 获取包括子命令自身的参数最大长度
     * @return >0
     */
    public int getMaxArgumentLength(){
        return 1;
    }

    /**
     * 执行该命令
     * @param pSender 命令的执行者
     * @param pArgs 参数
     * @return 执行成功与否(默认为true)
     */
    public abstract boolean execute(CommandSender pSender,String[] pArgs);

    /**
     * 获取该命令的帮助的文本
     * @param pAll true帮扩help帮助命令,false则排除
     * @return 帮助文本的合集,如果没有帮助指令,集合为Empty
     */
    public abstract ArrayList<String> getHelp(CommandSender pSender,boolean pAll);

}
