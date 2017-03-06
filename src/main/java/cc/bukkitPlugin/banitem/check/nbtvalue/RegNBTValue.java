package cc.bukkitPlugin.banitem.check.nbtvalue;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import cc.bukkitPlugin.commons.Log;

public class RegNBTValue extends ANBTValue{

    public static final String mHeadMark="reg|";

    private Pattern mPattern;

    protected RegNBTValue(){}

    public RegNBTValue(String pValue){
        super(pValue);

        try{
            this.mPattern=Pattern.compile(pValue);
        }catch(PatternSyntaxException exp){
            Log.severe("正则表达式型NBT值["+this.mValue+"]语法错误");
        }
    }

    @Override
    public boolean isInRange(String pValue){
        return this.mPattern!=null&&this.mPattern.matcher(pValue).find();
    }

    @Override
    public String getHeadMark(){
        return RegNBTValue.mHeadMark;
    }

    @Override
    public String getDescription(){
        return "以 "+mHeadMark+" 开头的正则表达式";
    }

}
