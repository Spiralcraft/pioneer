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
import java.net.URL;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * <p>For ReviewFixesTest.assy.xml. As an error page, names the servlet that
 *   failed. Otherwise "?error" sends an error, "?throw" throws an exception,
 *   "?nested" includes another servlet and then sends an error, and "?size"
 *   gives the size of the response's buffer and then sets a smaller one.
 * </p>
 *
 * <p>For DispatchPathTest.assy.xml, "?include=PATH" includes a path, in which
 *   "+" is a space, and a request without any of these gives its URI and
 *   query.
 * </p>
 *
 * <p>For EscapedPathTest.assy.xml, "?real=PATH" tells whether the context
 *   gives a file for a path, and the file's name.
 * </p>
 *
 * <p>For RequestPathTest.assy.xml, "?paths" gives the servlet path, the path
 *   info and the URI of the request, and "?resource=PATH" tells whether the
 *   context gives a resource for a path. "(NUL)" stands for that character.
 * </p>
 *
 * <p>For ServletMappingTest.assy.xml, "?mapped" gives the name of the servlet,
 *   the servlet path and the path info.
 * </p>
 */
public class ReviewServlet
  extends HttpServlet
{
  private static final long serialVersionUID=1L;

  @Override
  protected void service
    (HttpServletRequest request,HttpServletResponse response)
    throws ServletException,IOException
  {
    String query=request.getQueryString();
    if (request.getAttribute("javax.servlet.error.status_code")!=null)
    {
      response.getWriter().print
        ("failed: "+request.getAttribute("javax.servlet.error.servlet_name"));
    }
    else if ("error".equals(query))
    { response.sendError(410);
    }
    else if ("throw".equals(query))
    { throw new ServletException("Thrown for the test");
    }
    else if ("nested".equals(query))
    {
      request.getRequestDispatcher("/other/").include(request,response);
      response.sendError(410);
    }
    else if ("size".equals(query))
    {
      int size=response.getBufferSize();
      response.setBufferSize(1000);
      response.getWriter().print("size: "+size);
    }
    else if (query!=null && query.startsWith("include="))
    {
      RequestDispatcher dispatcher
        =request.getRequestDispatcher
          (query.substring("include=".length()).replace('+',' '));
      if (dispatcher==null)
      { response.getWriter().print("no dispatcher");
      }
      else
      { dispatcher.include(request,response);
      }
    }
    else if ("paths".equals(query))
    {
      response.setCharacterEncoding("UTF-8");
      response.getWriter().print
        ("["+request.getServletPath()+"]["+request.getPathInfo()+"]["
        +request.getRequestURI()+"]"
        );
    }
    else if ("mapped".equals(query))
    {
      response.getWriter().print
        (getServletName()+"["+request.getServletPath()+"]["
        +request.getPathInfo()+"]"
        );
    }
    else if (query!=null && query.startsWith("real="))
    {
      String realPath
        =getServletContext().getRealPath
          (query.substring("real=".length()).replace("(NUL)","\0"));
      response.getWriter().print
        (realPath==null
        ?"no file;"
        :"file "+new File(realPath).getName()+";"
        );
    }
    else if (query!=null && query.startsWith("resource="))
    {
      URL resource
        =getServletContext().getResource
          (query.substring("resource=".length()));
      try (InputStream in=resource.openStream())
      { response.getWriter().print("a resource;");
      }
      catch (IOException x)
      { response.getWriter().print("no resource;");
      }
    }
    else
    {
      response.getWriter().print
        ("reached "+request.getRequestURI()+(query!=null?"?"+query:"")+";");
    }
  }
}
