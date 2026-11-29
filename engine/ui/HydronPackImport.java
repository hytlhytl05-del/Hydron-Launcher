package net.kdt.pojavlaunch;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.Locale;
import java.util.zip.ZipFile;

final public class HydronPackImport {
    private static final long MAX_BYTES = 512L*1024*1024;
    public static void install(Context context, Uri uri, File dir, boolean resourcePack) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create destination");
        String name = "pack.zip";
        try (Cursor c = context.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if(c != null && c.moveToFirst() && c.getString(0) != null) name=c.getString(0);
        }
        name=name.replaceAll("[^\\p{L}\\p{N}._ -]", "_");
        if(name.length()>96) name=name.substring(0,96);
        if(!name.toLowerCase(Locale.ROOT).endsWith(".zip")) name+=".zip";
        File temporary=File.createTempFile("hydron-", ".part", dir);
        try {
            try(InputStream in=context.getContentResolver().openInputStream(uri); OutputStream out=new FileOutputStream(temporary)){
                if(in==null)throw new IOException("Cannot read document");
                byte[] buf=new byte[65536]; long total=0; int n;
                while((n=in.read(buf))!=-1){total+=n;if(total>MAX_BYTES)throw new IOException("Pack larger than 512 MB");out.write(buf,0,n);}
            }
            try(ZipFile zip=new ZipFile(temporary)){
                if(resourcePack && (zip.getEntry("pack.mcmeta")==null || zip.getEntry("pack.mcmeta").isDirectory()))
                    throw new IOException("Missing pack.mcmeta at archive root");
                if(!resourcePack && !zip.stream().anyMatch(e->e.getName().startsWith("shaders/")&&!e.isDirectory()))
                    throw new IOException("Missing shaders folder at archive root");
            }
            File target=new File(dir,name); int i=1;
            while(target.exists())target=new File(dir,name.substring(0,name.length()-4)+"-"+(i++)+".zip");
            if(!temporary.renameTo(target))throw new IOException("Cannot save archive");
        } finally { if(temporary.exists())temporary.delete(); }
    }
}
