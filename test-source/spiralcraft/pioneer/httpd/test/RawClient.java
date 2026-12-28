//
// Copyright (c) 2026 Michael Toth
// Spiralcraft Inc., All Rights Reserved
//
// This package is part of the Spiralcraft project and is licensed under
// a multiple-license framework.
//
// You may not use this file except in compliance with the terms found in the
// SPIRALCRAFT-LICENSE.txt file at the top of this distribution, or available
// at http://www.spiralcraft.org/licensing/SPIRALCRAFT-LICENSE.txt.
//
// Unless otherwise agreed to in writing, this software is distributed on an
// "AS IS" basis, WITHOUT WARRANTY OF ANY KIND, either express or implied.
//
package spiralcraft.pioneer.httpd.test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/**
 * <p>A minimal HTTP/1.1 client over a socket, for HttpsOnlyTest.assy.xml:
 *   sends the Host it is given, follows no redirect, and returns the
 *   response head as the server wrote it. Its TLS accepts any certificate,
 *   since the test server's key is made for the run.
 * </p>
 */
public class RawClient
{
  private static final int TIMEOUT_MS=5000;

  /**
   * <p>The status line and headers of the response, one per line.
   * </p>
   */
  public static String head
    (boolean tls,int port,String method,String host,String path)
    throws Exception
  {
    try (Socket socket=open(tls,port))
    {
      OutputStream out=socket.getOutputStream();
      String body="POST".equals(method)?"x":"";
      String request
        =method+" "+path+" HTTP/1.1\r\n"
        +"Host: "+host+"\r\n"
        +"Connection: close\r\n"
        +(body.isEmpty()?"":"Content-Length: "+body.length()+"\r\n")
        +"\r\n"
        +body;
      out.write(request.getBytes(StandardCharsets.ISO_8859_1));
      out.flush();
      return readHead(socket.getInputStream());
    }
  }

  /**
   * <p>What follows the headers of the reply, to the end of the connection.
   * </p>
   */
  public static String body(int port,String method,String host,String path)
    throws Exception
  {
    try (Socket socket=open(false,port))
    {
      send(socket,method,host,path,true);
      InputStream in=socket.getInputStream();
      readHead(in);
      return new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
    }
  }

  /**
   * <p>The status line and headers for a file of the test's own webroot, asked
   *   for by its full path on this machine, put after a prefix such as
   *   "/published/" or "/published/file:".
   * </p>
   */
  public static String headOfFullPath
    (int port,String host,String prefix,String name)
    throws Exception
  {
    return head
      (false
      ,port
      ,"GET"
      ,host
      ,prefix+new File("webroot",name).getAbsoluteFile().toURI().getRawPath()
      );
  }

  /**
   * <p>The whole reply to a GET of path with just these header lines, which
   *   are separated by "|" and sent as they are, to the end of the
   *   connection. "Connection: close" is one of them, unless the server is
   *   to close.
   * </p>
   */
  public static String reply(int port,String path,String headerLines)
    throws Exception
  {
    return exchange
      (port
      ,"GET "+path+" HTTP/1.1\r\n"
      +headerLines.replace("|","\r\n")+"\r\n"
      +"\r\n"
      );
  }

  /**
   * <p>The status line and headers which a GET of nextPath gets on the
   *   connection that a GET of path, by a client which accepts only JSON, was
   *   sent on just before.
   * </p>
   */
  public static String jsonThenGet
    (int port,String host,String path,String nextPath)
    throws Exception
  {
    String both
      =reply
        (port
        ,path
        ,"Host: "+host+"|Accept: application/json||"
         +"GET "+nextPath+" HTTP/1.1|Host: "+host+"|Connection: close"
        );
    return both.substring(both.indexOf("HTTP/1.1",1));
  }

  /**
   * <p>The whole reply to a GET of a page with a head of just this size, from
   *   the request line to the empty line, padded with one long header or with
   *   many short ones.
   * </p>
   */
  public static String headOf(int port,int size,boolean oneLine)
    throws Exception
  { return exchange(port,pad(HEAD_START,size-2,oneLine)+"\r\n");
  }

  /**
   * <p>The whole reply to a head which ends with the header line that takes it
   *   to this size. The server is to refuse it there, with nothing left
   *   unread, since that could reset the connection before the reply is read.
   * </p>
   */
  public static String unendedHeadOf(int port,int size,boolean oneLine)
    throws Exception
  { return exchange(port,pad(HEAD_START,size,oneLine));
  }

  /**
   * <p>The whole reply to a request line of this size, with nothing after it.
   * </p>
   */
  public static String requestLineOf(int port,int size)
    throws Exception
  {
    String start="GET /test.html?";
    String end=" HTTP/1.1\r\n";
    return exchange
      (port,start+"a".repeat(size-start.length()-end.length())+end);
  }

  /**
   * <p>How many of two requests on one connection, each with a head of this
   *   size, are answered with 200.
   * </p>
   */
  public static int twoHeadsOf(int port,int size)
    throws Exception
  {
    String open=HEAD_START.replace("Connection: close\r\n","");
    String replies
      =exchange
        (port
        ,pad(open,size-2,false)+"\r\n"+pad(HEAD_START,size-2,false)+"\r\n"
        );
    return replies.split("HTTP/1.1 200",-1).length-1;
  }

  /**
   * <p>The whole reply to a POST with a body of this size.
   * </p>
   */
  public static String post(int port,String host,String path,int size)
    throws Exception
  {
    return exchange
      (port
      ,"POST "+path+" HTTP/1.1\r\n"
      +"Host: "+host+"\r\n"
      +"Connection: close\r\n"
      +"Content-Length: "+size+"\r\n"
      +"\r\n"
      +"a".repeat(size)
      );
  }

  private static final String HEAD_START
    ="GET /test.html HTTP/1.1\r\nHost: off.test\r\nConnection: close\r\n";

  private static String pad(String start,int size,boolean oneLine)
  {
    StringBuilder head=new StringBuilder(start);
    while (head.length()<size)
    {
      int left=size-head.length();
      // Leaves enough for one more line, or nothing
      int line=oneLine || left<128?left:64;
      head.append("X-Fill: ").append("a".repeat(line-10)).append("\r\n");
    }
    return head.toString();
  }

  private static String exchange(int port,String request)
    throws Exception
  {
    try (Socket socket=open(false,port))
    {
      OutputStream out=socket.getOutputStream();
      out.write(request.getBytes(StandardCharsets.ISO_8859_1));
      out.flush();
      return new String
        (socket.getInputStream().readAllBytes(),StandardCharsets.ISO_8859_1)
        .replace("\r\n","\n");
    }
  }

  /**
   * <p>Whether a GET of BodyServlet's "?block=START,LEN" gives that part of
   *   its array and nothing else, with ",small" after the few bytes written
   *   before it: "ok", or what is wrong.
   * </p>
   */
  public static String block
    (boolean tls,int port,String host,int start,int len,String option)
    throws Exception
  {
    String expected
      =(option.equals("small")?BodyServlet.SMALL:"")
      +new String(BodyServlet.block(start,len),StandardCharsets.ISO_8859_1);
    try (Socket socket=open(tls,port))
    {
      send
        (socket
        ,"GET"
        ,host
        ,"/body/?block="+start+","+len+(option.isEmpty()?"":","+option)
        ,true
        );
      InputStream in=socket.getInputStream();
      boolean chunked=readHead(in).contains("Transfer-Encoding: chunked");
      if (chunked==option.equals("length"))
      { return "chunked: "+chunked;
      }
      String body
        =new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
      if (chunked)
      {
        body=dechunk(body);
        if (body==null)
        { return "bad chunks";
        }
      }
      return body.equals(expected)
        ?"ok"
        :"wrong body, "+body.length()+" of "+expected.length()+" bytes";
    }
  }

  /**
   * <p>The content of a chunked body, or null if it is not made of whole
   *   chunks up to an end chunk, with nothing after it.
   * </p>
   */
  private static String dechunk(String body)
  {
    StringBuilder content=new StringBuilder();
    int pos=0;
    while (true)
    {
      int eol=body.indexOf("\r\n",pos);
      if (eol<0 || !body.substring(pos,eol).matches("[0-9a-f]{1,7}"))
      { return null;
      }
      int len=Integer.parseInt(body.substring(pos,eol),16);
      int end=eol+2+len;
      if (!body.startsWith("\r\n",end))
      { return null;
      }
      if (len==0)
      { return end+2==body.length()?content.toString():null;
      }
      content.append(body,eol+2,end);
      pos=end+2;
    }
  }

  /**
   * <p>The status line and headers which a GET of nextPath gets on the
   *   connection that a HEAD of path was sent on just before.
   * </p>
   */
  public static String headThenGet
    (int port,String host,String path,String nextPath)
    throws Exception
  {
    try (Socket socket=open(false,port))
    {
      send(socket,"HEAD",host,path,false);
      readHead(socket.getInputStream());
      send(socket,"GET",host,nextPath,true);
      return readHead(socket.getInputStream());
    }
  }

  private static void send
    (Socket socket,String method,String host,String path,boolean close)
    throws IOException
  {
    String request
      =method+" "+path+" HTTP/1.1\r\n"
      +"Host: "+host+"\r\n"
      +(close?"Connection: close\r\n":"")
      +"\r\n";
    OutputStream out=socket.getOutputStream();
    out.write(request.getBytes(StandardCharsets.ISO_8859_1));
    out.flush();
  }

  /**
   * <p>The Set-Cookie line for the named cookie, or "" for none.
   * </p>
   */
  public static String cookie
    (boolean tls,int port,String host,String path,String name)
    throws Exception
  {
    for (String line: head(tls,port,"GET",host,path).split("\n"))
    {
      if (line.startsWith("Set-Cookie: "+name+"="))
      { return line;
      }
    }
    return "";
  }

  private static Socket open(boolean tls,int port)
    throws Exception
  {
    Socket socket
      =tls
      ?trustAll().getSocketFactory().createSocket()
      :new Socket();
    socket.connect(new InetSocketAddress("127.0.0.1",port),TIMEOUT_MS);
    socket.setSoTimeout(TIMEOUT_MS);
    return socket;
  }

  private static String readHead(InputStream in)
    throws IOException
  {
    ByteArrayOutputStream head=new ByteArrayOutputStream();
    int matched=0;
    int b;
    while (matched<4 && (b=in.read())>=0)
    {
      head.write(b);
      matched=(b==(matched%2==0?'\r':'\n'))?matched+1:(b=='\r'?1:0);
    }
    return head.toString(StandardCharsets.ISO_8859_1.name())
      .replace("\r\n","\n")
      .trim();
  }

  private static SSLContext trustAll()
    throws Exception
  {
    TrustManager[] any
      ={ new X509TrustManager()
        {
          @Override
          public void checkClientTrusted(X509Certificate[] chain,String type)
          { }

          @Override
          public void checkServerTrusted(X509Certificate[] chain,String type)
          { }

          @Override
          public X509Certificate[] getAcceptedIssuers()
          { return new X509Certificate[0];
          }
        }
      };
    SSLContext context=SSLContext.getInstance("TLS");
    context.init(null,any,null);
    return context;
  }
}
