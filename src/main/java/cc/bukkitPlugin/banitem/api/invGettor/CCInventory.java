package cc.bukkitPlugin.banitem.api.invGettor;

/**
 * 用于包装Mod物品<br>
 * 由于一些Mod返回的对象是NMS的ItemStack[],而不是NMS的Inv<br>
 * 此时可以实现该接口,在插件检查完物品后,会调用onOpEnd方法<br>
 * 
 */
public interface CCInventory{

    /**插件检查完物品后调用,此函数用于将背包物品设置回NMS的Mod中*/
    void onOpEnd();

}
