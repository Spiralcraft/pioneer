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
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * <p>For BodyLimitTest.assy.xml: posts to the test server a body of one size
 *   while the head gives another, and at a pace, and gives the first line of
 *   the reply.
 * </p>
 */
public class BodyLimitCheck
{
  private static final int PORT=47180;

  /**
   * <p>Post a body at once, all of it
   * </p>
   */
  public static String post(String host,String path,int size)
    throws Exception
  { return paced(host,path,size,size,0);
  }

  /**
   * <p>Give the size of a body in the head, and send none of it
   * </p>
   */
  public static String claim(String host,String path,int size)
    throws Exception
  { return paced(host,path,size,0,0);
  }

  /**
   * <p>Post a body in pieces, with a pause after each, until there is a reply
   * </p>
   */
  public static String paced
    (String host,String path,int size,int piece,int pauseMs)
    throws Exception
  {
    try (Socket socket=new Socket("localhost",PORT))
    {
      socket.setSoTimeout(15000);
      OutputStream out=socket.getOutputStream();
      InputStream in=socket.getInputStream();
      out.write
        (("POST "+path+" HTTP/1.1\r\nHost: "+host
          +"\r\nContent-Type: application/x-www-form-urlencoded"
          +"\r\nContent-Length: "+size
          +"\r\nConnection: close\r\n\r\n"
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();
      try
      {
        int sent=0;
        while (piece>0 && sent<size && in.available()==0)
        {
          int count=Math.min(piece,size-sent);
          out.write("a".repeat(count).getBytes(StandardCharsets.ISO_8859_1));
          out.flush();
          sent+=count;
          Thread.sleep(pauseMs);
        }
      }
      catch (IOException x)
      {
        // The server has closed its end; the reply can still be there
      }
      return firstLine(in);
    }
  }

  private static String firstLine(InputStream in)
    throws IOException
  {
    ByteArrayOutputStream line=new ByteArrayOutputStream();
    int c;
    while ((c=in.read())>=0 && c!='\r')
    { line.write(c);
    }
    return line.toString("ISO-8859-1");
  }
}
