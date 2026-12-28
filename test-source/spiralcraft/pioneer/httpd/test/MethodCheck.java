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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.servlet.http.HttpServletRequest;

/**
 * <p>For MethodTest.assy.xml: a handler that reads the body of a request, and
 *   a client that sends any method.
 * </p>
 */
public class MethodCheck
{
  private static final int PORT=47180;

  /**
   * <p>For a handler: the method, and what there is of the body, read to its
   *   end whether the request has one or not
   * </p>
   */
  public static String read(HttpServletRequest request)
    throws IOException
  {
    return "["+request.getMethod()+" "
      +new String
        (request.getInputStream().readAllBytes(),StandardCharsets.ISO_8859_1)
      +"]";
  }

  /**
   * <p>The status of the reply to a request with this body, the methods that
   *   the reply allows, and what read() gave
   * </p>
   */
  public static String send(String method,String host,String path,String body)
    throws Exception
  {
    String reply
      =exchange
        (method+" "+path+" HTTP/1.1\r\nHost: "+host
        +"\r\nContent-Type: application/octet-stream\r\nContent-Length: "
        +body.length()+"\r\nConnection: close\r\n\r\n"+body
        );
    int allow=reply.indexOf("\r\nAllow: ");
    return status(reply)
      +(allow<0
        ?""
        :" allows "+reply.substring(allow+9,reply.indexOf("\r\n",allow+2))
       )
      +given(reply);
  }

  /**
   * <p>Put a file into a folder of out, where a file.txt with the text "old"
   *   is: the reply, and what is in the file after it
   * </p>
   */
  public static String put(String path,String name)
    throws Exception
  {
    Path folder=Files.createDirectories(Paths.get("out"+path));
    Path file=folder.resolve(name);
    Files.deleteIfExists(folder.resolve("new.txt"));
    Files.write(folder.resolve("file.txt"),"old".getBytes("US-ASCII"));
    return send("PUT","put-file.test",path+name,"new")+", "
      +(Files.exists(file)
        ?new String(Files.readAllBytes(file),StandardCharsets.ISO_8859_1)
        :"no file"
       );
  }

  /**
   * <p>Two requests sent at once on one connection, the first of them to the
   *   handler and without a body: the status of each reply, and what read()
   *   gave for the first
   * </p>
   */
  public static String twoAtOnce(String method,String lengthHeader)
    throws Exception
  {
    String reply
      =exchange
        (method+" /rpc-upload/read HTTP/1.1\r\nHost: put.test\r\n"
        +(lengthHeader.isEmpty()?"":lengthHeader+"\r\n")
        +"\r\nGET /unguarded/page.webui HTTP/1.1\r\nHost: put.test"
        +"\r\nConnection: close\r\n\r\n"
        );
    int second=reply.indexOf("HTTP/1.1 ",1);
    return status(reply)+given(reply)
      +(second<0?", no second reply":", "+status(reply.substring(second)));
  }

  /**
   * <p>A client that sends the head of a PUT, with "Expect: 100-continue",
   *   and the body only once it is told to: whether it is, the status of the
   *   reply, what read() gave, and what becomes of the connection, on which it
   *   then sends another request
   * </p>
   */
  public static String askFirst(String version,String host,String path,int size)
    throws Exception
  {
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(5000);
      OutputStream out=socket.getOutputStream();
      InputStream in=socket.getInputStream();
      out.write
        (("PUT "+path+" HTTP/"+version+"\r\nHost: "+host
          +"\r\nContent-Type: application/octet-stream\r\nExpect: 100-Continue"
          +"\r\nConnection: keep-alive\r\nContent-Length: "+size+"\r\n\r\n"
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();

      String ret="";
      if (version.equals("1.0"))
      { out.write("a".repeat(size).getBytes(StandardCharsets.ISO_8859_1));
      }
      String head=head(in);
      if (status(head).equals("100"))
      {
        ret="told, ";
        out.write("a".repeat(size).getBytes(StandardCharsets.ISO_8859_1));
        out.flush();
        head=head(in);
      }
      ret+=status(head);
      if (head.contains("Connection: close"))
      {
        String rest
          =new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
        return ret+given(rest)+", closed";
      }

      out.write
        (("GET /unguarded/page.webui HTTP/1.1\r\nHost: put.test"
          +"\r\nConnection: close\r\n\r\n"
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();
      String rest=new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
      int second=rest.indexOf("HTTP/1.1 ");
      return ret+given(rest)
        +(second<0?", no second reply":", "+status(rest.substring(second)));
    }
  }

  private static String head(InputStream in)
    throws IOException
  {
    StringBuilder head=new StringBuilder();
    int c;
    while (head.indexOf("\r\n\r\n")<0 && (c=in.read())>=0)
    { head.append((char) c);
    }
    return head.toString();
  }

  private static String status(String reply)
  { return reply.length()<12?"no reply":reply.substring(9,12);
  }

  private static String given(String reply)
  {
    int start=reply.indexOf('[');
    return start<0?"":" "+reply.substring(start,reply.indexOf(']',start)+1);
  }

  private static String exchange(String request)
    throws Exception
  {
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(5000);
      OutputStream out=socket.getOutputStream();
      out.write(request.getBytes(StandardCharsets.ISO_8859_1));
      out.flush();
      return new String
        (socket.getInputStream().readAllBytes(),StandardCharsets.ISO_8859_1);
    }
  }
}
