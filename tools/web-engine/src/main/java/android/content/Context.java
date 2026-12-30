package android.content;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
public class Context {
    public final Assets assets=new Assets();
    public Assets getAssets(){return assets;}
    public static final class Assets {
        private final HashMap<String,String> files=new HashMap<>();
        public void put(String name,String data){files.put(name,data);}
        public InputStream open(String name)throws IOException{
            String value=files.get(name);
            if(value==null)throw new IOException("Missing asset "+name);
            return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
        }
    }
}
