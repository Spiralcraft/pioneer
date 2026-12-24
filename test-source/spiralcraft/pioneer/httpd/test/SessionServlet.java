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
 * <p>Makes a session and answers in plain text, for the session cookie
 *   assertions of HttpsOnlyTest.assy.xml.
 * </p>
 */
public class SessionServlet
  extends HttpServlet
{
  private static final long serialVersionUID=1L;

  @Override
  protected void doGet(HttpServletRequest request,HttpServletResponse response)
    throws IOException
  {
    request.getSession(true);
    response.setContentType("text/plain");
    response.getWriter().write("session\n");
  }
}
