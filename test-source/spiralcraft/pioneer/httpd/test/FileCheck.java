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
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <p>For ControlFileTest, DotFileTest, RedirectFilterTest and RequestURLTest:
 *   what the server answers, in short.
 * </p>
 */
public class FileCheck
{
  private static final int PORT=47180;
  private static final Path DOTS=Paths.get("out","dots");

  /**
   * <p>The status of the reply, and where it redirects to, without the
   *   address of the server itself
   * </p>
   */
  public static String answer(String host,String path)
    throws Exception
  {
    String head=RawClient.head(false,PORT,"GET",host,path);
    Matcher location=Pattern.compile("(?m)^Location: (.*)$").matcher(head);
    return head.substring("HTTP/1.1 ".length(),"HTTP/1.1 200".length())
      +(location.find()
        ?" "+location.group(1).trim().replace("http://"+host,"")
        :""
       );
  }

  /**
   * <p>The status for a file in out/dots, and whether the request has changed
   *   it
   * </p>
   */
  public static String dots(String host,String method,String name)
    throws Exception
  {
    makeDots();
    if (!method.equals("PUT"))
    { return answer(host,"/dots/"+name);
    }
    return put(host,"/dots/"+name)
      +(Files.size(DOTS.resolve(name))!=1?" written":"");
  }

  private static String put(String host,String path)
    throws IOException
  {
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(5000);
      socket.getOutputStream().write
        (("PUT "+path+" HTTP/1.1\r\nHost: "+host
          +"\r\nContent-Length: 3\r\nConnection: close\r\n\r\nnew"
         ).getBytes(StandardCharsets.US_ASCII)
        );
      return new String
        (socket.getInputStream().readAllBytes(),StandardCharsets.ISO_8859_1)
          .substring("HTTP/1.1 ".length(),"HTTP/1.1 200".length());
    }
  }

  /**
   * <p>The names in the listing of out/dots, and then their links
   * </p>
   */
  public static String listing()
    throws Exception
  {
    makeDots();
    StringBuilder names=new StringBuilder();
    StringBuilder links=new StringBuilder();
    Matcher entry
      =Pattern.compile("<A href=\"http://dots.test/dots/(.*?)\">(.*?)</A>")
        .matcher(RawClient.body(PORT,"GET","dots.test","/dots/"));
    TreeMap<String,String> entries=new TreeMap<String,String>();
    while (entry.find())
    { entries.put(entry.group(1),entry.group(2));
    }
    for (String link:entries.keySet())
    {
      names.append(entries.get(link)).append(" ");
      links.append(" ").append(link);
    }
    return names+"|"+links;
  }

  private static void makeDots()
    throws IOException
  {
    for (String name:new String[]
          {"a.b.html",".env",".folder/a.html",".well-known/a.html"
          ,".well-known/.env",".listed",".also","c&lt; d.html"
          }
        )
    {
      Path file=DOTS.resolve(name);
      Files.createDirectories(file.getParent());
      Files.write(file,"x".getBytes(StandardCharsets.US_ASCII));
    }
  }
}
