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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * <p>For UploadFolderTest.assy.xml: sends files to the pages in
 *   webroot/upload, which save them in out/uploads/root, and tells the status
 *   of the reply, what there is in out/uploads after it, and whether the
 *   action of the form was run.
 * </p>
 */
public class UploadFolderCheck
{
  private static final int PORT=47180;
  private static final Path TOP=new File("out","uploads").toPath();

  private static volatile boolean posted;

  /**
   * <p>The folder where the pages save
   * </p>
   */
  public static URI root()
  { return TOP.resolve("root").toFile().getAbsoluteFile().toURI();
  }

  /**
   * <p>The action of the forms
   * </p>
   */
  public static boolean posted()
  {
    posted=true;
    return true;
  }

  /**
   * <p>Send a file with a name
   * </p>
   */
  public static String named(String page,String filename)
    throws Exception
  { return multipart(page,file(filename));
  }

  /**
   * <p>Send a file after a value that gives it another name
   * </p>
   */
  public static String renamed(String filename)
    throws Exception
  { return multipart("name",value("f.filename",filename)+file("a.txt"));
  }

  /**
   * <p>Send the name and the location of a file of the server, and no file
   * </p>
   */
  public static String forged(boolean multipart)
    throws Exception
  {
    String location=new File("FileServlet.xml").getAbsoluteFile().toURI()
      .toString();
    return multipart
      ?multipart
        ("name",value("f.filename","a.xml")+value("f.temporaryURI",location))
      :post
        ("name"
        ,"application/x-www-form-urlencoded"
        ,"f.filename=a.xml&f.temporaryURI="
          +URLEncoder.encode(location,"UTF-8")
        );
  }

  /**
   * <p>Send the location of a file of the server to an rpc handler that copies
   *   what it is given: whether it got it
   * </p>
   */
  public static String forgedRpc()
    throws Exception
  {
    File kept=new File("out","upload-kept");
    Files.deleteIfExists(kept.toPath());
    exchange
      ("POST"
      ,"/rpc-upload/copy"
      ,""
      ,"application/x-www-form-urlencoded"
      ,"f.temporaryURI="
        +URLEncoder.encode
          (new File("FileServlet.xml").getAbsoluteFile().toURI().toString()
          ,"UTF-8"
          )
      );
    return kept.exists()?"copied":"not copied";
  }

  private static String file(String filename)
  {
    return "--XX\r\nContent-Disposition: form-data; name=\"f\"; filename=\""
      +filename+"\"\r\nContent-Type: text/plain\r\n\r\nthe file\r\n";
  }

  private static String value(String name,String value)
  {
    return "--XX\r\nContent-Disposition: form-data; name=\""+name
      +"\"\r\n\r\n"+value+"\r\n";
  }

  private static String multipart(String page,String parts)
    throws Exception
  {
    return post
      (page,"multipart/form-data; boundary=XX",parts+"--XX--\r\n");
  }

  private static String post(String page,String type,String body)
    throws Exception
  {
    clear();
    Files.createDirectories(TOP.resolve("root").resolve("sub"));
    posted=false;
    String form=exchange("GET","/upload/"+page+".webui","",null,"");
    String cookie=between(form,"Set-Cookie: ",";");
    String action=between(form,"action=\"","\"").replace("&amp;","&");
    String reply=exchange("POST",action,cookie,type,body);
    return reply.substring("HTTP/1.1 ".length(),"HTTP/1.1 200".length())
      +" "+files()+(posted?" posted":"");
  }

  private static String between(String text,String before,String after)
  {
    int start=text.indexOf(before)+before.length();
    return text.substring(start,text.indexOf(after,start));
  }

  private static List<String> files()
    throws IOException
  {
    try (Stream<Path> all=Files.walk(TOP))
    {
      return all.filter(Files::isRegularFile)
        .map(path -> TOP.relativize(path).toString().replace('\\','/'))
        .sorted().collect(Collectors.toList());
    }
  }

  private static void clear()
    throws IOException
  {
    if (Files.exists(TOP))
    {
      List<Path> paths;
      try (Stream<Path> all=Files.walk(TOP))
      { paths=all.collect(Collectors.toList());
      }
      for (int i=paths.size()-1;i>=0;i--)
      { Files.delete(paths.get(i));
      }
    }
  }

  private static String exchange
    (String method,String path,String cookie,String type,String body)
    throws IOException
  {
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(5000);
      OutputStream out=socket.getOutputStream();
      out.write
        ((method+" "+path+" HTTP/1.1\r\nHost: ui.test"
          +(cookie.isEmpty()?"":"\r\nCookie: "+cookie)
          +(type==null
            ?""
            :"\r\nContent-Type: "+type+"\r\nContent-Length: "+body.length()
           )
          +"\r\nConnection: close\r\n\r\n"+body
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();
      InputStream in=socket.getInputStream();
      return new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
    }
  }
}
