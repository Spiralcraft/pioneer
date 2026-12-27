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
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import spiralcraft.pioneer.httpd.ServerOutputStream;

/**
 * <p>Writes a body for any method, HEAD included, and gives no length, for
 *   HeadTest.assy.xml. "?length" gives the length; "?replace" writes, and
 *   then replaces what it wrote with a reply of status 410.
 * </p>
 *
 * <p>For LargeWriteTest.assy.xml, "?block=START,LEN" writes that part of a
 *   longer array in one call. After it, ",length" gives the length, ",small"
 *   writes a few bytes first, and ",unbuffered" turns off the buffer.
 * </p>
 *
 * <p>For HeadLimitTest.assy.xml, "?read" reads the body of the request and
 *   writes its length.
 * </p>
 */
public class BodyServlet
  extends HttpServlet
{
  private static final long serialVersionUID=1L;

  static final String SMALL="small ";

  /**
   * <p>What "?block=START,LEN" writes: no two parts of it are alike, so a
   *   wrong offset shows.
   * </p>
   */
  static byte[] block(int start,int len)
  { return Arrays.copyOfRange(numbers(start+len),start,start+len);
  }

  private static byte[] numbers(int len)
  {
    StringBuilder out=new StringBuilder(len+8);
    for (int i=0;out.length()<len;i++)
    { out.append(i).append(' ');
    }
    return out.substring(0,len).getBytes(StandardCharsets.US_ASCII);
  }

  @Override
  protected void service
    (HttpServletRequest request,HttpServletResponse response)
    throws IOException
  {
    byte[] body="body\n".getBytes();
    response.setContentType("text/plain");
    String query=request.getQueryString();
    if (query!=null && query.startsWith("block="))
    {
      writeBlock(response,query.substring("block=".length()).split(","));
      return;
    }
    if ("read".equals(query))
    {
      int length=request.getInputStream().readAllBytes().length;
      body=("read "+length).getBytes();
    }
    if ("length".equals(request.getQueryString()))
    { response.setContentLength(body.length);
    }
    else if ("replace".equals(request.getQueryString()))
    {
      response.setContentLength(body.length);
      response.getOutputStream().write(body);
      response.reset();
      response.setStatus(410);
    }
    response.getOutputStream().write(body);
  }

  private void writeBlock(HttpServletResponse response,String[] options)
    throws IOException
  {
    int start=Integer.parseInt(options[0]);
    int len=Integer.parseInt(options[1]);
    String option=options.length>2?options[2]:"";

    ServletOutputStream out=response.getOutputStream();
    if (option.equals("length"))
    { response.setContentLength(len);
    }
    else if (option.equals("small"))
    { out.write(SMALL.getBytes(StandardCharsets.US_ASCII));
    }
    else if (option.equals("unbuffered"))
    { ((ServerOutputStream) out).setBuffering(false);
    }
    // Longer than the part written, at the end too
    out.write(numbers(start+len+10),start,len);
  }
}
