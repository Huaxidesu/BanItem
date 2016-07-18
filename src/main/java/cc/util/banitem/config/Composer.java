package cc.util.banitem.config;

import java.util.ArrayList;
import java.util.Arrays;

import org.apache.commons.lang.StringUtils;

public class Composer{
    
    private int mIndent=0;
    private char mWrapper='\'';
    private char mPathSeparator;
    @Deprecated
    private int mLineIndex=-1;
    private String[] mSourceLines;
    private String[] mLines;
    private CommentedYamlConfig mConfig;
    private ArrayList<String> mContent;
    
    private int mLastCommentLineIndex=-1;
    private ArrayList<String> mComment=new ArrayList<>();
    
    private Composer(CommentedYamlConfig pConfig,String pContent){
        this.mSourceLines=pContent.split("[\\r]?\n");
        this.mLines=Arrays.copyOf(this.mSourceLines,this.mSourceLines.length);
        this.mConfig=pConfig;
        this.mPathSeparator=this.mConfig.options().pathSeparator();
    }
    
    public static boolean collectCommentFromString(CommentedYamlConfig pConfig,String pContent){
        Composer tComposer=new Composer(pConfig,pContent);
        YamlNode rootNode=new YamlNode();
        rootNode.mName="";
        rootNode.mWeight=-1;
        try{
            while(tComposer.haveUnhandleLine()){
                tComposer.convertNodeAndGetComment(rootNode,-1);
            }
        }catch(Throwable exp){
            return false;
        }
        return true;
    }
    
    public static String putCommentToString(CommentedYamlConfig pConfig,String pContent){
        Composer tComposer=new Composer(pConfig,pContent);
        tComposer.mContent=new ArrayList<>();
        YamlNode rootNode=new YamlNode();
        rootNode.mName="";
        rootNode.mWeight=-1;
        try{
            while(tComposer.haveUnhandleLine()){
                tComposer.convertNodeAndSetComment(rootNode,-1);
            }
        }catch(Throwable exp){
            return pContent;
        }
        StringBuilder builder=new StringBuilder();
        for(String sStr : tComposer.mContent){
            builder.append(sStr);
            builder.append(System.getProperty("line.separator", "\n"));
        }
        return builder.toString();
    }
    
    private YamlNode getMapValue(){
        YamlNode rootNode=new YamlNode();
        rootNode.mName="";
        rootNode.mWeight=-1;
        while(this.mLineIndex<this.mLines.length){
            this.convertNode(rootNode,-1);
        }
        return rootNode;
    }
    
    private Object convertList(int pWeight,int pListDeep,String pLine){
        ArrayList<Object> listValue=new ArrayList<>();
        while(true){
            if(!this.isCloseLine(pLine)){
                String partLine=null;
                this.alreadyHandleLine();
                if(!this.haveUnhandleLine()){
                    this.log("行未闭合");
                    return pLine+this.mWrapper;
                }
                partLine=this.getNextUnhandleLine();
                pLine+=partLine.trim();
            }
            LineObject tLine=this.getLineType(pLine);
            switch(tLine.mLineType){
            case Comment:
                this.log("#字符必须包裹在单引号之间,或List的值后不能添加注释");
                return "''";
            case List:
                listValue.add(this.convertList(pWeight,pListDeep+1,tLine.mValue));
                break;
            case Node_Empty:
                this.setNextUnhandleLine(this.getBlank(this.mIndent*(pWeight+pListDeep))+tLine.mName+":");
                return this.convertNode(null,pWeight+pListDeep-1);
            case Node_Valued:
                this.setNextUnhandleLine(this.getBlank(this.mIndent*(pWeight+pListDeep))+tLine.mName+": "+tLine.mValue);
                return this.convertNode(null,pWeight+pListDeep-1);
            case String:
                this.alreadyHandleLine();
                return tLine.mValue;
            }
            while(true){
                if(!this.haveUnhandleLine())
                    return listValue;
                pLine=this.getNextUnhandleLine();
                int tWeight=-1;
                boolean firstComment=true;
                while((tWeight=this.getWeight(pLine))==-1){
                    this.addComment(pLine,firstComment);
                    firstComment=false;
                    this.alreadyHandleLine();
                    if(!this.haveUnhandleLine()) return listValue;
                    pLine=this.getNextUnhandleLine();
                }
                if(tWeight==pWeight+pListDeep){  //同级别的行,在本函数中处理
                    break;
                }
                else if(tWeight>pWeight+pListDeep){
                    this.log("缩进错误");
                    this.alreadyHandleLine();
                    continue;
                }else{  //高级别行,在上个函数中处理
                    return listValue;
                }
            }
        }
    }

    private Object convertListAndSetComment(int pWeight,int pListDeep,String pLine){
        ArrayList<Object> listValue=new ArrayList<>();
        while(true){
            if(!this.isCloseLine(pLine)){
                String partLine=null;
                this.alreadyHandleLine();
                if(!this.haveUnhandleLine()){
                    this.log("行未闭合");
                    return pLine+this.mWrapper;
                }
                partLine=this.getNextUnhandleLine();
                pLine+=partLine.trim();
            }
            LineObject tLine=this.getLineType(pLine);
            switch(tLine.mLineType){
            case Comment:
                this.log("#字符必须包裹在单引号之间,或List的值后不能添加注释");
                return "''";
            case List:
                listValue.add(this.convertListAndSetComment(pWeight,pListDeep+1,tLine.mValue));
                break;
            case Node_Empty:
                this.setNextUnhandleLine(this.getBlank(this.mIndent*(pWeight+pListDeep))+tLine.mName+":");
                return this.convertNodeAndSetComment(null,pWeight+pListDeep-1);
            case Node_Valued:
                this.setNextUnhandleLine(this.getBlank(this.mIndent*(pWeight+pListDeep))+tLine.mName+": "+tLine.mValue);
                return this.convertNodeAndSetComment(null,pWeight+pListDeep-1);
            case String:
                this.alreadyHandleLine();
                return tLine.mValue;
            }
            while(true){
                if(!this.haveUnhandleLine())
                    return listValue;
                pLine=this.getNextUnhandleLine();
                int tWeight=-1;
                boolean firstComment=true;
                while((tWeight=this.getWeight(pLine))==-1){
                    this.addComment(pLine,firstComment);
                    firstComment=false;
                    this.alreadyHandleLine();
                    if(!this.haveUnhandleLine()) return listValue;
                    pLine=this.getNextUnhandleLine();
                }
                if(tWeight==pWeight+pListDeep){  //同级别的行,在本函数中处理
                    break;
                }
                else if(tWeight>pWeight+pListDeep){
                    this.log("缩进错误");
                    this.alreadyHandleLine();
                    continue;
                }else{  //高级别行,在上个函数中处理
                    return listValue;
                }
            }
        }
    }
    
    /**
     * 将注释从配置管理器导入到字符串中
     * @param pParent
     * @param pParentWeight
     * @return
     */
    private Object convertNodeAndSetComment(YamlNode pParent,int pParentWeight){
        YamlNode lastChild=null;
        String fullPath=null;
        while(this.haveUnhandleLine()){
            String nowLine=this.getNextUnhandleLine();
            int tWeight=-1;
            boolean firstComment=true;
            while((tWeight=this.getWeight(nowLine))==-1){
                this.addComment(nowLine,firstComment);
                firstComment=false;
                this.alreadyHandleLine();
                if(!this.haveUnhandleLine()) return null;
                nowLine=this.getNextUnhandleLine();
            }
            if(tWeight==pParentWeight){   //与父节点同级
                return lastChild;
            }
            if(tWeight==pParentWeight+1){ //直接子节点
                YamlNode nowNode=new YamlNode();
                LineObject tLine=this.getLineType(nowLine);
                nowNode.mWeight=tLine.mWeight;
                nowNode.mName=tLine.mName;
                switch(tLine.mLineType){        //此处不可能是注释节点
                case List:
                    if(lastChild==null){
                        this.log("错误的缩进");
                        this.alreadyHandleLine();
                        continue;
                    }
                    this.convertList(tLine.mWeight,1,tLine.mValue);
                    continue;
                case Comment:
                    // 不可能为注释
                    break;
                case Node_Valued:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    nowNode.setParent(pParent);
                    if((fullPath=nowNode.getFullPath(this.mPathSeparator))!=null){
                        this.addCommentToContent(nowNode.mWeight,this.mConfig.getComments(fullPath));
                    }
                    this.alreadyHandleLine();
                    if(!this.isCloseLine(tLine.mValue)){
                        String partLine=null;
                        do{
                            if(!this.haveUnhandleLine()){
                                this.log("行未闭合");
                                return nowNode;
                            }
                            partLine=this.getNextUnhandleLine();
                            tLine.mValue+=partLine.trim();
                            this.alreadyHandleLine();
                        }while(this.hasCloseMark(partLine));
                    }
                    return nowNode;
                case Node_Empty:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    nowNode.setParent(pParent);
                    if((fullPath=nowNode.getFullPath(this.mPathSeparator))!=null){
                        this.addCommentToContent(nowNode.mWeight,this.mConfig.getComments(fullPath));
                    }
                    lastChild=nowNode;
                    this.alreadyHandleLine();
                    break;
                case String:
                    this.alreadyHandleLine();
                    if(this.isCloseLine(tLine.mValue)){
                        this.log("此处不应该有"+nowLine+",是否缺少冒号?");
                        continue;
                    }else{
                        if(!this.haveUnhandleLine()){
                            this.log("行未闭合");
                            continue;
                        }
                        this.setNextUnhandleLine(this.getBlank(this.mIndent*tLine.mWeight)+tLine.mValue+(this.getNextUnhandleLine().trim()));
                        continue;
                    }
                }
            }else if(tWeight==pParentWeight+2){   //孙子节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                this.convertNodeAndSetComment(lastChild,lastChild.mWeight);
            }else if(tWeight<pParentWeight){   //上级节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                return lastChild;
            }else{  //下下...级节点,缩进过多
                this.log("错误的缩进");
                this.alreadyHandleLine();
                continue;
            }
        }
        return null;
    }
    
    /**
     * 从字符串中取出注释
     * @param pParent
     * @param pParentWeight
     * @return
     */
    private Object convertNodeAndGetComment(YamlNode pParent,int pParentWeight){
        YamlNode lastChild=null;
        String fullPath=null;
        while(this.haveUnhandleLine()){
            String nowLine=this.getNextUnhandleLine();
            int tWeight=-1;
            boolean firstComment=true;
            while((tWeight=this.getWeight(nowLine))==-1){
                this.addComment(nowLine,firstComment);
                firstComment=false;
                this.alreadyHandleLine();
                if(!this.haveUnhandleLine()) return null;
                nowLine=this.getNextUnhandleLine();
            }
            if(tWeight==pParentWeight){   //与父节点同级
                return lastChild;
            }
            if(tWeight==pParentWeight+1){ //直接子节点
                YamlNode nowNode=new YamlNode();
                LineObject tLine=this.getLineType(nowLine);
                nowNode.mWeight=tLine.mWeight;
                nowNode.mName=tLine.mName;
                switch(tLine.mLineType){        //此处不可能是注释节点
                case List:
                    if(lastChild==null){
                        this.log("错误的缩进");
                        this.alreadyHandleLine();
                        continue;
                    }
                    this.convertList(tLine.mWeight,1,tLine.mValue);
                    continue;
                case Comment:
                    // 不可能为注释
                    break;
                case Node_Valued:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    this.alreadyHandleLine();
                    if(!this.isCloseLine(tLine.mValue)){
                        String partLine=null;
                        do{
                            if(!this.haveUnhandleLine()){
                                this.log("行未闭合");
                                return nowNode;
                            }
                            partLine=this.getNextUnhandleLine();
                            tLine.mValue+=partLine.trim();
                            this.alreadyHandleLine();
                        }while(this.hasCloseMark(partLine));
                    }
                    nowNode.setParent(pParent);
                    if(!this.mComment.isEmpty()&&(fullPath=nowNode.getFullPath(this.mPathSeparator))!=null){
                        this.mConfig.setComments(fullPath,this.mComment);
                        this.mComment.clear();
                    }
                    return nowNode;
                case Node_Empty:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    nowNode.setParent(pParent);
                    if(!this.mComment.isEmpty()&&(fullPath=nowNode.getFullPath(this.mPathSeparator))!=null){
                        this.mConfig.setComments(fullPath,this.mComment);
                        this.mComment.clear();
                    }
                    lastChild=nowNode;
                    this.alreadyHandleLine();
                    break;
                case String:
                    this.alreadyHandleLine();
                    if(this.isCloseLine(tLine.mValue)){
                        this.log("此处不应该有"+nowLine+",是否缺少冒号?");
                        continue;
                    }else{
                        if(!this.haveUnhandleLine()){
                            this.log("行未闭合");
                            continue;
                        }
                        this.setNextUnhandleLine(this.getBlank(this.mIndent*tLine.mWeight)+tLine.mValue+(this.getNextUnhandleLine().trim()));
                        continue;
                    }
                }
            }else if(tWeight==pParentWeight+2){   //孙子节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                this.convertNodeAndGetComment(lastChild,lastChild.mWeight);
            }else if(tWeight<pParentWeight){   //上级节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                return lastChild;
            }else{  //下下...级节点,缩进过多
                this.log("错误的缩进");
                this.alreadyHandleLine();
                continue;
            }
        }
        return null;
    }
    
    private Object convertNode(YamlNode pParent,int pParentWeight){
        YamlNode lastChild=null;
        while(this.haveUnhandleLine()){
            String nowLine=this.getNextUnhandleLine();
            int tWeight=-1;
            boolean firstComment=true;
            while((tWeight=this.getWeight(nowLine))==-1){
                this.addComment(nowLine,firstComment);
                firstComment=false;
                this.alreadyHandleLine();
                if(!this.haveUnhandleLine()) return null;
                nowLine=this.getNextUnhandleLine();
            }
            if(tWeight==pParentWeight){   //与父节点同级
                return lastChild;
            }
            if(tWeight==pParentWeight+1){ //直接子节点
                YamlNode nowNode=new YamlNode();
                LineObject tLine=this.getLineType(nowLine);
                nowNode.mWeight=tLine.mWeight;
                nowNode.mName=tLine.mName;
                switch(tLine.mLineType){        //此处不可能是注释节点
                case List:
                    if(lastChild==null){
                        this.log("错误的缩进");
                        this.alreadyHandleLine();
                        continue;
                    }
                    this.convertList(tLine.mWeight,1,tLine.mValue);
                    continue;
                case Comment:
                    // 不可能为注释
                    break;
                case Node_Valued:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    this.alreadyHandleLine();
                    if(!this.isCloseLine(tLine.mValue)){
                        String partLine=null;
                        do{
                            if(!this.haveUnhandleLine()){
                                this.log("行未闭合");
                                return nowNode;
                            }
                            partLine=this.getNextUnhandleLine();
                            tLine.mValue+=partLine.trim();
                            this.alreadyHandleLine();
                        }while(this.hasCloseMark(partLine));
                    }
                    nowNode.setParent(pParent);
                    return nowNode;
                case Node_Empty:
                    if(lastChild!=null){
                        return lastChild;
                    }
                    nowNode.setParent(pParent);
                    lastChild=nowNode;
                    this.alreadyHandleLine();
                    break;
                case String:
                    this.alreadyHandleLine();
                    if(this.isCloseLine(tLine.mValue)){
                        this.log("此处不应该有"+nowLine+",是否缺少冒号?");
                        continue;
                    }else{
                        if(!this.haveUnhandleLine()){
                            this.log("行未闭合");
                            continue;
                        }
                        this.setNextUnhandleLine(this.getBlank(this.mIndent*tLine.mWeight)+tLine.mValue+(this.getNextUnhandleLine().trim()));
                        continue;
                    }
                }
            }else if(tWeight==pParentWeight+2){   //孙子节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                this.convertNode(lastChild,lastChild.mWeight);
            }else if(tWeight<pParentWeight){   //上级节点
                if(lastChild==null){
                    this.log("错误的缩进");
                    this.alreadyHandleLine();
                    continue;
                }
                return lastChild;
            }else{  //下下...级节点,缩进过多
                this.log("错误的缩进");
                this.alreadyHandleLine();
                continue;
            }
        }
        return null;
    }
    
    public boolean haveUnhandleLine(){
        return this.mLineIndex+1<this.mLines.length;
    }
    
    public String getNextUnhandleLine(){
        if(!this.haveUnhandleLine()) return null;
        return this.mLines[this.mLineIndex+1];
    }
    
    public boolean setNextUnhandleLine(String pNewLine){
        if(!this.haveUnhandleLine()) return false;
        this.mLines[this.mLineIndex+1]=pNewLine;
        return true;
    }
    
    public void alreadyHandleLine(){
        this.mLineIndex++;
        if(this.mContent!=null){
            this.mContent.add(this.mSourceLines[this.mLineIndex]);
        }
    }
    
    private String getBlank(int pCount){
        if(pCount<=0) return "";
        StringBuilder sb=new StringBuilder();
        while(pCount-->0){
            sb.append(' ');
        }
        return sb.toString();
    }
  
    private void addCommentToContent(int pWeight,ArrayList<String> pComments){
        if(pComments==null||pComments.isEmpty()) return;
        String blackPrefix=this.getBlank(pWeight*this.mIndent)+"# ";
        for(String commentLine : pComments)
            this.mContent.add(blackPrefix+commentLine);
    }
    
    /**
     * 添加行到注释
     * @param pLine 行
     * @param pReset 是否清空原注释
     */
    private void addComment(String pLine,boolean pReset){
        if(pReset) this.mComment.clear();
        pLine=pLine.trim();
        int startPos=0;
        if(pLine.startsWith("#")){
            startPos=1;
            if(pLine.length()>2&&pLine.charAt(1)==' ')
                startPos=2;
        }
        this.mComment.add(pLine.substring(startPos));
    }
    
    /**
     * 获取行的权重
     * <p>如果返回-1,说明该行是注释行</p>
     * @param pLine 行
     * @return 权重
     */
    private int getWeight(String pLine){
        if(StringUtils.isBlank(pLine)) return -1;
        char[] tLineChars=pLine.toCharArray();
        int i=0,weight=-1;
        for(;i<tLineChars.length;i++)
            if(tLineChars[i]!=' ') break;
        if(i==0) weight=0;
        else{
            if(this.mIndent==0)
                this.mIndent=i;
            weight=i/this.mIndent;
        }
        if(tLineChars[i]=='#') return -1;
        else return weight;
    }
    
    private LineObject getLineType(String pLine){
        
        LineObject tLine=new LineObject();
        if(StringUtils.isBlank(pLine)){
            tLine.mLineType=LineType.Comment;
            tLine.mValue=pLine;
            return tLine;
        }
        char[] tLineChars=pLine.toCharArray();
        int i=0;
        for(;i<tLineChars.length;i++)
            if(tLineChars[i]!=' ') break;
        if(i==0) tLine.mWeight=0;
        else{
            if(this.mIndent==0)
                this.mIndent=i;
            tLine.mWeight=i/this.mIndent;
        }
        pLine=new String(tLineChars,i,tLineChars.length-i).trim();
        if(pLine.startsWith("#")){
            tLine.mLineType=LineType.Comment;
            if(pLine.length()>=2&&pLine.charAt(1)==' ')
                tLine.mValue=pLine.substring(2);
            else tLine.mValue=pLine.substring(1);
            return tLine;
        }else if(pLine.startsWith("- ")){
            tLine.mLineType=LineType.List;
            if(this.mIndent==0){
                int tPos=2;
                for(;tPos<pLine.length();tPos++)
                    if(pLine.charAt(tPos)!=' ') break;
                if(tPos>=pLine.length()){
                    this.log("错误的配置在第"+this.mLineIndex+"行,List无值时,必须填充双单引号");
                }
                this.mIndent=tPos;
            }
            tLine.mValue=pLine.substring(this.mIndent);
            return tLine;
        }else{
            char[] arrs=pLine.toCharArray();
            i=1;
            boolean warp=(arrs[0]==this.mWrapper);
            while(i<arrs.length){
                char c=arrs[i++];
                if(warp){
                    if(c==this.mWrapper){
                        if(i>=arrs.length) break;       //没字符了,作为字符串处理
                        if(arrs[i]!=this.mWrapper){
                            warp=false;   //'后面不是单引号,warp到尾部
                            if(arrs[i]!=':'){
                                this.log("第"+this.mLineIndex+"可能配置错误,缺少冒号?");
                            }
                        }else i++;   //如果是单引号,跳过这个字符的检查
                    }
                }else{
                    if(c==':'){
                        if(i>=arrs.length){       //不带值的节点
                            tLine.mLineType=LineType.Node_Empty;
                            int start=0,end=arrs.length-1;
                            if(arrs[0]==this.mWrapper){
                                start++;
                                end--;
                            }
                            if(start==end){//空标签节点
                                this.log("第"+this.mLineIndex+"使用了空标签");
                            }
                            tLine.mName=new String(arrs,start,end);
                            return tLine;
                        }
                        if(arrs[i]==' '){    //带值的节点,后面肯定有值,因为已经trim过了
                            tLine.mLineType=LineType.Node_Valued;
                            int start=0,end=i-1;
                            if(arrs[0]==this.mWrapper){
                                start++;
                                end--;
                            }
                            if(start==end){//空标签节点
                                this.log("第"+this.mLineIndex+"使用了空标签");
                            }
                            tLine.mName=new String(arrs,start,end);
                            tLine.mValue=new String(arrs,i+1,arrs.length-i-1);
                            return tLine;
                        }
                    }
                }
            }
            tLine.mLineType=LineType.String;
            tLine.mValue=new String(arrs);
            return tLine;
        }
    }
    
    private void log(String pMsg){
        System.out.println("第"+(this.mLineIndex+1)+"行配置错误,"+pMsg);
    }
    
    private boolean isCloseLine(String pLine){
        if(StringUtils.isBlank(pLine)) return true;
        pLine=pLine.trim();
        if(pLine.charAt(0)!=this.mWrapper) return true;
        if(pLine.length()==1) return false;
        return pLine.charAt(pLine.length()-1)==this.mWrapper;
    }
    
    private boolean hasCloseMark(String pLine){
        if(StringUtils.isBlank(pLine)) return false;
        return pLine.charAt(pLine.length()-1)==this.mWrapper;
    }
    
}
