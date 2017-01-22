package cc.bukkitPlugin.banitem.api.invGettor;

import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * 背包适配器,按需求实现需要实现的方法
 *
 */
public abstract class AInvAdapter implements Inventory{

    @Override
    public int getMaxStackSize(){
        throw new UnsupportedOperationException();
    }

    @Override
    public void setMaxStackSize(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public String getName(){
        throw new UnsupportedOperationException();
    }

    @Override
    public HashMap<Integer,ItemStack> addItem(ItemStack...pItems) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public HashMap<Integer,ItemStack> removeItem(ItemStack...paramArrayOfItemStack) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(Material paramMaterial) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(ItemStack paramItemStack){
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(int paramInt1,int paramInt2){
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(Material paramMaterial,int paramInt) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean contains(ItemStack paramItemStack,int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean containsAtLeast(ItemStack paramItemStack,int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public HashMap<Integer,? extends ItemStack> all(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public HashMap<Integer,? extends ItemStack> all(Material paramMaterial) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public HashMap<Integer,? extends ItemStack> all(ItemStack paramItemStack){
        throw new UnsupportedOperationException();
    }

    @Override
    public int first(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public int first(Material paramMaterial) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public int first(ItemStack paramItemStack){
        throw new UnsupportedOperationException();
    }

    @Override
    public int firstEmpty(){
        throw new UnsupportedOperationException();
    }

    @Override
    public void remove(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public void remove(Material paramMaterial) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public void remove(ItemStack paramItemStack){
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear(){
        throw new UnsupportedOperationException();
    }

    @Override
    public List<HumanEntity> getViewers(){
        throw new UnsupportedOperationException();
    }

    @Override
    public String getTitle(){
        throw new UnsupportedOperationException();
    }

    @Override
    public InventoryType getType(){
        throw new UnsupportedOperationException();
    }

    @Override
    public InventoryHolder getHolder(){
        throw new UnsupportedOperationException();
    }

    @Override
    public ListIterator<ItemStack> iterator(){
        throw new UnsupportedOperationException();
    }

    @Override
    public ListIterator<ItemStack> iterator(int paramInt){
        throw new UnsupportedOperationException();
    }

    @Override
    public ItemStack[] getStorageContents(){
        throw new UnsupportedOperationException();
    }

    @Override
    public void setStorageContents(ItemStack[] items) throws IllegalArgumentException{
        throw new UnsupportedOperationException();
    }

    @Override
    public Location getLocation(){
        throw new UnsupportedOperationException();
    }

}
