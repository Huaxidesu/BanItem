package cc.bukkitPlugin.banitem.util;

public class NoCaseKey implements Cloneable{

    private final String mRawKey;
    private final String mLowerKey;

    /**
     * 创建一个简单的包装Key
     * @param pRawKey key名字
     */
    private NoCaseKey(String pRawKey){
        this.mRawKey=pRawKey;
        this.mLowerKey=pRawKey==null?null:pRawKey.toLowerCase();
    }

    /**Key名字,{@link NoCaseKey#defaultKey}返回null*/
    public String getRawKey(){
        return this.mRawKey;
    }

    @Override
    public int hashCode(){
        return this.mLowerKey==null?0:this.mLowerKey.hashCode();
    }

    @Override
    public boolean equals(Object pObj){
        if(pObj==this)
            return true;
        return pObj!=null&&pObj.getClass()==this.getClass()&&pObj.hashCode()==this.hashCode();
    }

    @Override
    protected Object clone(){
        return new NoCaseKey(this.mRawKey);
    }

    @Override
    public String toString(){
        return this.mRawKey==null?"":this.mRawKey.toString();
    }

    public static NoCaseKey create(String pRawKey){
        return new NoCaseKey(pRawKey);
    }

}
