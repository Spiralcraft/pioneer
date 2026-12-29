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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;

import spiralcraft.security.auth.AuthSession;
import spiralcraft.security.auth.TestAuthenticator;
import spiralcraft.servlet.webui.ServiceContext;

/**
 * <p>For RequestURLTest: what its pages call, and what they print
 * </p>
 */
public class RequestURLCheck
{
  private String url;

  /**
   * <p>A login which nobody has made
   * </p>
   */
  public static AuthSession login()
  { return new TestAuthenticator().createSession();
  }

  /**
   * <p>Keeps an address
   * </p>
   */
  public static RequestURLCheck first(String url)
  {
    RequestURLCheck ret=new RequestURLCheck();
    ret.url=url;
    return ret;
  }

  public String getUrl()
  { return url;
  }

  /**
   * <p>Redirects as an action of a page does, to the parameter "to"
   * </p>
   *
   * @return where to
   */
  public static String go(HttpServletRequest request)
    throws Exception
  {
    ServiceContext context=ServiceContext.get();
    context.redirect(request.getParameter("to"));
    return "{"+context.getRedirectURI()+"}";
  }

  /**
   * <p>What a page prints between "{" and "}", without the address of the
   *   server
   * </p>
   */
  public static String printed(String path)
    throws Exception
  {
    String body=RawClient.body(47180,"GET","ui.test",path);
    Matcher printed=Pattern.compile("(?s)\\{(.*?)\\}").matcher(body);
    return printed.find()
      ?printed.group(1).trim().replace("http://ui.test","")
      :body;
  }
}
