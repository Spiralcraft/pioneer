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

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>Writes a body for any method, HEAD included, and gives no length, for
 *   HeadTest.assy.xml. "?length" gives the length; "?replace" writes, and
 *   then replaces what it wrote with a reply of status 410.
 * </p>
 */
public class BodyServlet
  extends HttpServlet
{
  private static final long serialVersionUID=1L;

  @Override
  protected void service
    (HttpServletRequest request,HttpServletResponse response)
    throws IOException
  {
    byte[] body="body\n".getBytes();
    response.setContentType("text/plain");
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
}
