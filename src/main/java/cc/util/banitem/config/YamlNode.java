package cc.util.banitem.config;

import java.util.ArrayList;

import org.apache.commons.lang.StringUtils;

public class YamlNode{

    public static YamlNode empty;

    private ArrayList<String> mComment=new ArrayList<>();
    public int mWeight;
    public String mName;
    private YamlNode mParent;
    
    public void setComment(ArrayList<String> pComment){
        if(pComment==null||pComment.isEmpty()) return;
        this.mComment.clear();
        this.mComment.addAll(pComment);
    }
    
    public String getFullPath(char pPathSeparator){
        if(this.mParent==null){
            if(this.mWeight<0) return "";
            else return null;
        }
        String parentPath=this.mParent.getFullPath(pPathSeparator);
        if(parentPath==null) return null;
        if(parentPath.isEmpty()) return this.mName;
        else return parentPath+pPathSeparator+this.mName;
    }

    public void setParent(YamlNode pNode){
        this.mParent=pNode;
    }
    
//    /**
//     * 
//     * @param pValue
//     * @param pValueType 本实例的值的类型
//     */
//    public void putChild(Object pValue,ValueType pValueType){
//        if(pValue==null) return;
//        if(pValueType==ValueType.List){
//            if(this.mValue==null) this.mValue=new ArrayList<>();
//            ArrayList<Object> tValues=(ArrayList<Object>)this.mValue;
//            tValues.add(pValue);
//        }else if(pValueType==ValueType.Map){
//            if(this.mValue==null) this.mValue=new LinkedHashMap<>();
//            LinkedHashMap<String,YamlNode> tValues=(LinkedHashMap<String,YamlNode>)this.mValue;
//            YamlNode tValue=(YamlNode)pValue;
//            tValue.mParent=this;
//            tValues.put(tValue.mName,tValue);
//        }
//    }

    @Override
    public String toString(){
        StringBuilder sb=new StringBuilder();
        sb.append(YamlNode.getBlank(this.mWeight));
        if(StringUtils.isEmpty(this.mName)) this.mName="";
        return sb.append("\"").append(mName).append("\"").append(":")/*.append(this.mValue)*/.toString();
    }

    private static String getBlank(int pCount){
        if(pCount<=0) return "";
        StringBuilder sb=new StringBuilder();
        while(pCount-->0){
            sb.append(' ');
        }
        return sb.toString();
    }

}
