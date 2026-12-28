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
 * <p>For BodyLimitTest.assy.xml: asks for a parameter twice, and answers with
 *   202 if it fails both times, and 200 if it does not
 * </p>
 */
public class ParameterServlet
  extends HttpServlet
{
  private static final long serialVersionUID=1L;

  @Override
  protected void doPost
    (HttpServletRequest request,HttpServletResponse response)
    throws IOException
  {
    int failures=0;
    for (int i=0;i<2;i++)
    {
      try
      { request.getParameter("a");
      }
      catch (IllegalStateException x)
      { failures++;
      }
    }
    response.setStatus(failures==2?202:failures==0?200:500);
  }
}
