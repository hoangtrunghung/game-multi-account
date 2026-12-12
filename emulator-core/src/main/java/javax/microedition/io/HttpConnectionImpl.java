package javax.microedition.io;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class HttpConnectionImpl implements HttpConnection {
    private HttpURLConnection conn;
    private String url;
    private String requestMethod = GET;
    private Map<String, String> requestProps = new HashMap<>();

    public HttpConnectionImpl(String url) throws IOException {
        this.url = url;
        URL u = new URL(url);
        this.conn = (HttpURLConnection) u.openConnection();
        this.conn.setDoInput(true);
    }

    @Override public String getURL() { return url; }

    @Override public String getProtocol() {
        try { return new URL(url).getProtocol(); } catch (Exception e) { return "http"; }
    }

    @Override public String getHost() {
        try { return new URL(url).getHost(); } catch (Exception e) { return ""; }
    }

    @Override public String getFile() {
        try { return new URL(url).getFile(); } catch (Exception e) { return ""; }
    }

    @Override public String getRef() { return null; }
    @Override public String getQuery() { return null; }
    @Override public int getPort() { return conn.getURL().getPort(); }
    @Override public String getRequestMethod() { return requestMethod; }

    @Override public void setRequestMethod(String method) throws IOException {
        this.requestMethod = method;
        conn.setRequestMethod(method);
        if (POST.equals(method)) conn.setDoOutput(true);
    }

    @Override public String getRequestProperty(String key) { return requestProps.get(key); }

    @Override public void setRequestProperty(String key, String value) throws IOException {
        requestProps.put(key, value);
        conn.setRequestProperty(key, value);
    }

    @Override public int getResponseCode() throws IOException { return conn.getResponseCode(); }
    @Override public String getResponseMessage() throws IOException { return conn.getResponseMessage(); }
    @Override public long getExpiration() throws IOException { return conn.getExpiration(); }
    @Override public long getDate() throws IOException { return conn.getDate(); }
    @Override public long getLastModified() throws IOException { return conn.getLastModified(); }
    @Override public String getHeaderField(String name) throws IOException { return conn.getHeaderField(name); }
    @Override public int getHeaderFieldInt(String name, int def) throws IOException { return conn.getHeaderFieldInt(name, def); }
    @Override public long getHeaderFieldDate(String name, long def) throws IOException { return conn.getHeaderFieldDate(name, def); }
    @Override public String getHeaderField(int n) throws IOException { return conn.getHeaderField(n); }
    @Override public String getHeaderFieldKey(int n) throws IOException { return conn.getHeaderFieldKey(n); }

    @Override public String getType() { return conn.getContentType(); }
    @Override public String getEncoding() { return conn.getContentEncoding(); }
    @Override public long getLength() { return conn.getContentLength(); }

    @Override public InputStream openInputStream() throws IOException { return conn.getInputStream(); }
    @Override public DataInputStream openDataInputStream() throws IOException { return new DataInputStream(openInputStream()); }
    @Override public OutputStream openOutputStream() throws IOException { return conn.getOutputStream(); }
    @Override public DataOutputStream openDataOutputStream() throws IOException { return new DataOutputStream(openOutputStream()); }

    @Override public void close() throws IOException { conn.disconnect(); }
}