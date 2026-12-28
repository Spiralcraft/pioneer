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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * <p>For BodyLimitTest.assy.xml: posts to the test server a body of one size
 *   while the head gives another, and at a pace, and gives the first line of
 *   the reply.
 * </p>
 */
public class BodyLimitCheck
{
  private static final int PORT=47180;
  private static final String FORM="application/x-www-form-urlencoded";

  /**
   * <p>Post a form at once, all of it
   * </p>
   */
  public static String post(String host,String path,int size)
    throws Exception
  { return paced(host,path,size,size,0);
  }

  /**
   * <p>Post values of these sizes, and a file, as a multipart form
   * </p>
   */
  public static String values
    (String path,int firstSize,int secondSize,int fileSize)
    throws Exception
  {
    String part="--XX\r\nContent-Disposition: form-data; name=";
    String body
      =part+"\"a\"\r\n\r\n"+"a".repeat(firstSize)+"\r\n"
      +part+"\"b\"\r\n\r\n"+"b".repeat(secondSize)+"\r\n"
      +part+"\"f\"; filename=\"f.txt\"\r\nContent-Type: text/plain\r\n\r\n"
      +"f".repeat(fileSize)+"\r\n--XX--\r\n";
    return send
      ("body.test",path,"multipart/form-data; boundary=XX",body.length()
      ,body,body.length(),0
      );
  }

  /**
   * <p>Post a form of this many fields
   * </p>
   */
  public static String fields(String host,String path,int count)
    throws Exception
  {
    String body="a=1"+"&a=1".repeat(count-1);
    return send(host,path,FORM,body.length(),body,body.length(),0);
  }

  /**
   * <p>Post a multipart form of this many parts, the last one a file
   * </p>
   */
  public static String parts(String path,int count)
    throws Exception
  {
    String part="--XX\r\nContent-Disposition: form-data; name=\"a\"";
    String body
      =(part+"\r\n\r\n1\r\n").repeat(count-1)
      +part+"; filename=\"f.txt\"\r\nContent-Type: text/plain\r\n\r\n1\r\n"
      +"--XX--\r\n";
    return send
      ("body.test",path,"multipart/form-data; boundary=XX",body.length()
      ,body,body.length(),0
      );
  }

  /**
   * <p>Give the size of a form in the head, and send none of it
   * </p>
   */
  public static String claim(String host,String path,int size)
    throws Exception
  { return claim(host,path,FORM,size);
  }

  /**
   * <p>The same for another type of body
   * </p>
   */
  public static String claim(String host,String path,String type,int size)
    throws Exception
  { return send(host,path,type,size,"",0,0);
  }

  /**
   * <p>Post bodies at several paces at once, on body.test, where a body may
   *   fall behind 50 bytes a second for 1 second: those that do not get the
   *   status they should, so that "" is good.
   * </p>
   */
  public static String paces()
    throws Exception
  {
    String page="/unguarded/page.webui";
    List<Future<String>> results=new ArrayList<Future<String>>();
    ExecutorService executor=Executors.newCachedThreadPool();
    try
    {
      // 10 bytes a second, too slow, in the site and in one which has the
      //   grace time of the one above it
      results.add(executor.submit(() -> pace(page,20,1,100,"408")));
      results.add(executor.submit(() -> pace("/same"+page,20,1,100,"408")));
      // 100 bytes a second, over the rate and under the default one, for
      //   longer than the grace time
      results.add(executor.submit(() -> pace(page,160,10,100,"200")));
      results.add(executor.submit(() -> pace("/same"+page,160,10,100,"200")));
      // Too slow, where there is no rate
      results.add(executor.submit(() -> pace("/unlimited"+page,16,1,100,"200")));

      StringBuilder ret=new StringBuilder();
      for (Future<String> result: results)
      { ret.append(result.get());
      }
      return ret.toString();
    }
    finally
    { executor.shutdown();
    }
  }

  private static String pace
    (String path,int size,int piece,int pauseMs,String status)
    throws Exception
  {
    String reply=paced("body.test",path,size,piece,pauseMs);
    return reply.startsWith("HTTP/1.1 "+status)
      ?""
      :path+" by "+piece+": "+reply+"; ";
  }

  /**
   * <p>Post a form in pieces, with a pause after each, until there is a reply
   * </p>
   */
  private static String paced
    (String host,String path,int size,int piece,int pauseMs)
    throws Exception
  { return send(host,path,FORM,size,"a".repeat(size),piece,pauseMs);
  }

  private static String send
    (String host
    ,String path
    ,String type
    ,int size
    ,String body
    ,int piece
    ,int pauseMs
    )
    throws Exception
  {
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(15000);
      OutputStream out=socket.getOutputStream();
      InputStream in=socket.getInputStream();
      out.write
        (("POST "+path+" HTTP/1.1\r\nHost: "+host
          +"\r\nContent-Type: "+type
          +"\r\nContent-Length: "+size
          +"\r\nConnection: close\r\n\r\n"
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();
      try
      {
        int sent=0;
        while (sent<body.length() && in.available()==0)
        {
          int count=Math.min(piece,body.length()-sent);
          out.write
            (body.substring(sent,sent+count)
              .getBytes(StandardCharsets.ISO_8859_1)
            );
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
