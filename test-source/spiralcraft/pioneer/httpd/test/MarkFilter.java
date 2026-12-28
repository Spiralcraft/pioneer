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

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>For PatternMatchTest.assy.xml: adds a header to the replies it runs for.
 * </p>
 */
public class MarkFilter
  implements Filter
{
  @Override
  public void init(FilterConfig config)
  {
  }

  @Override
  public void doFilter
    (ServletRequest request,ServletResponse response,FilterChain chain)
    throws ServletException,IOException
  {
    ((HttpServletResponse) response).setHeader("X-Marked","yes");
    chain.doFilter(request,response);
  }

  @Override
  public void destroy()
  {
  }
}
