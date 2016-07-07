package cc.util.banitem;

import java.io.File;
import java.io.IOException;

public class FileUtil{

    /**
     * 删除一个文件,如果文件是文件夹,那么会删除这个文件夹中的所有内容
     */
    public static void deleteFile(File pFile){
        if(pFile==null) return;
        if(pFile.isDirectory())
            FileUtil.clearDir(pFile);
        if(!pFile.delete()){
            System.gc();
            pFile.delete();
        }
    }
    
    /**
     * 清空一个文件夹
     */
    public static void clearDir(File pDir){
        if(pDir==null||!pDir.isDirectory()) return;
        for(File sChildFile : pDir.listFiles()){
            FileUtil.deleteFile(sChildFile);
        }
    }
    
    /**
     * 创建一个新文件
     * @param pFile 要创建的文件
     * @param pReplace 是否替换已经存在的文件
     * @throws IOException 创建文件是发生的异常
     */
    public static void createNewFile(File pFile,boolean pReplace) throws IOException{
        if(pFile==null) return;
        if(pFile.isFile()){
            if(!pReplace) return;
            else FileUtil.deleteFile(pFile);
        }
        
        if(!pFile.getParentFile().isDirectory())
            pFile.getParentFile().mkdirs();
        pFile.createNewFile();
    }
    
}
