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
