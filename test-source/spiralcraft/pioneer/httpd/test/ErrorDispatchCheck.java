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
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.servlet.http.HttpServletRequest;

import spiralcraft.net.http.VariableMap;
import spiralcraft.servlet.webui.ServiceContext;

/**
 * <p>For ErrorDispatchTest.assy.xml: what a page is given, and a client that
 *   sends a body of any type.
 * </p>
 */
public class ErrorDispatchCheck
{
  private static final int PORT=47180;

  /**
   * <p>For a page: the method of the request, the one it had before it came to
   *   an error page, and the field "a" of the form that the page has read
   * </p>
   */
  public static String given(HttpServletRequest request)
  {
    VariableMap post=ServiceContext.get().getPost();
    return "["+request.getMethod()
      +" "+request.getAttribute("javax.servlet.error.method")
      +" "+(post!=null?post.getFirst("a"):null)
      +"]";
  }

  /**
   * <p>The status of the reply to a request with this body, what given() gave
   *   or the text of a file that stands for a page, and whether a session was
   *   started. No Content-Type is sent if the type is empty.
   * </p>
   */
  public static String send
    (String method,String host,String path,String type,String body)
    throws Exception
  {
    String reply
      =exchange
        (method+" "+path+" HTTP/1.1\r\nHost: "+host
        +(type.isEmpty()?"":"\r\nContent-Type: "+type)
        +"\r\nContent-Length: "+body.length()
        +"\r\nConnection: close\r\n\r\n"+body
        );
    int start=reply.indexOf('[');
    return reply.substring(9,12)
      +(start<0?"":" "+reply.substring(start,reply.indexOf(']',start)+1))
      +(reply.contains("Custom 404 error page")?" file":"")
      +(reply.contains("JSESSIONID=")?" session":"");
  }

  /**
   * <p>A multipart form with the field "a", sent to a page
   * </p>
   */
  public static String sendMultipart(String host,String path,String type)
    throws Exception
  {
    return send
      ("POST"
      ,host
      ,path
      ,type+"; boundary=XyZ"
      ,"--XyZ\r\nContent-Disposition: form-data; name=\"a\"\r\n\r\nb"
       +"\r\n--XyZ--\r\n"
      );
  }

  /**
   * <p>Put a file into a folder that is not there, on a site whose error page
   *   is a file that it could write: the status, and what is in the error
   *   page after it
   * </p>
   */
  public static String putNowhere()
    throws Exception
  {
    Path page
      =Files.createDirectories(Paths.get("out/error-put"))
        .resolve("404.html");
    Files.write(page,"[old]".getBytes("US-ASCII"));
    return send
      ("PUT","put-nowhere.test","/error-put/none/new.txt","text/plain","new")
      +", "+new String(Files.readAllBytes(page),"US-ASCII");
  }

  private static String exchange(String request)
    throws IOException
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
