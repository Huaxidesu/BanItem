package cc.plugin.banitem.core;

public class BanItemEnume{

    /**禁止列表查询结果类型*/
    public enum CheckedType{
        SELF,NBT
    }
    
    public enum OperateType{
        ADD,
        CHECK,
        REMOVE,
        TEST;

        public static OperateType getType(String pName){
            for(OperateType sT : OperateType.values()){
                if(pName.equalsIgnoreCase(sT.name())) return sT;
            }
            return null;
        }

    }

    public enum ListType{
        NBT("NBT检查列表"),
        BAN("物品黑名单"),
        USE("物品禁止使用列表");

        private String mName;

        ListType(String pName){
            this.mName=pName;
        }

        public String getName(){
            return this.mName;
        }

        public static ListType getType(String pName){
            for(ListType sT : ListType.values()){
                if(pName.equalsIgnoreCase(sT.name())) return sT;
            }
            return null;
        }

    }

}
