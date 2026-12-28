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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * <p>For RpcUploadTest.assy.xml: the handlers of an upload, and a client that
 *   sends one and tells what has become of its temporary file.
 * </p>
 */
public class UploadCheck
{
  private static final int PORT=47180;
  private static final String CONTENT="the file";

  private static volatile File uploaded;
  private static volatile File kept;

  /**
   * <p>A handler which copies the file, as most do
   * </p>
   */
  public static String copy(Object temporaryURI)
    throws IOException
  {
    receive(temporaryURI);
    Files.copy
      (uploaded.toPath(),kept.toPath(),StandardCopyOption.REPLACE_EXISTING);
    return "copied";
  }

  /**
   * <p>A handler which moves the file
   * </p>
   */
  public static String move(Object temporaryURI)
    throws IOException
  {
    receive(temporaryURI);
    Files.move
      (uploaded.toPath(),kept.toPath(),StandardCopyOption.REPLACE_EXISTING);
    return "moved";
  }

  /**
   * <p>A handler which fails once it has the file
   * </p>
   */
  public static String fail(Object temporaryURI)
    throws IOException
  {
    receive(temporaryURI);
    throw new IOException("Thrown for the test");
  }

  private static void receive(Object temporaryURI)
  {
    uploaded=new File(URI.create(temporaryURI.toString()));
    kept=new File("out","upload-kept");
  }

  /**
   * <p>Upload a file to a handler: the status of the reply, whether the
   *   temporary file is left, and what the handler has kept
   * </p>
   */
  public static String upload(String path)
    throws Exception
  {
    uploaded=null;
    Files.deleteIfExists(new File("out","upload-kept").toPath());
    String body
      ="--XX\r\nContent-Disposition: form-data; name=\"f\"; filename=\"a.txt\""
      +"\r\nContent-Type: text/plain\r\n\r\n"+CONTENT+"\r\n--XX--\r\n";
    String reply;
    try (Socket socket=new Socket("127.0.0.1",PORT))
    {
      socket.setSoTimeout(5000);
      OutputStream out=socket.getOutputStream();
      out.write
        (("POST "+path+" HTTP/1.1\r\nHost: ui.test"
          +"\r\nContent-Type: multipart/form-data; boundary=XX"
          +"\r\nContent-Length: "+body.length()
          +"\r\nConnection: close\r\n\r\n"+body
         ).getBytes(StandardCharsets.ISO_8859_1)
        );
      out.flush();
      InputStream in=socket.getInputStream();
      reply=new String(in.readAllBytes(),StandardCharsets.ISO_8859_1);
    }
    if (uploaded==null)
    { return "not received: "+reply;
    }

    // The reply can be here before the file is deleted
    for (int i=0;i<40 && uploaded.exists();i++)
    { Thread.sleep(50);
    }
    return reply.substring("HTTP/1.1 ".length(),"HTTP/1.1 200".length())
      +(uploaded.exists()?", left":", deleted")
      +(!kept.exists()
        ?""
        :", kept "
          +new String
            (Files.readAllBytes(kept.toPath()),StandardCharsets.ISO_8859_1)
       );
  }
}
