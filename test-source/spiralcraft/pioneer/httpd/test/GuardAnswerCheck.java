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

import java.nio.charset.StandardCharsets;

/**
 * <p>For GuardAnswerTest: what a refused visitor gets
 * </p>
 */
public class GuardAnswerCheck
{
  private static final String LENGTH="Content-Length: ";

  /**
   * @return the status; and where it redirects to, without the address of
   *   the server itself, or the text, as far as the length sent allows, or
   *   "*" for an error page. A body without a length is in chunks, and "0"
   *   is the end of them.
   */
  public static String answer(String path)
    throws Exception
  {
    path="/guard-answers/"+path;
    String answer=FileCheck.answer("ui.test",path);
    if (answer.length()>3)
    { return answer;
    }
    String body=RawClient.body(47180,"GET","ui.test",path);
    if (body.contains("<html>"))
    { return answer+" *";
    }
    String head=RawClient.head(false,47180,"GET","ui.test",path);
    int length=head.indexOf(LENGTH);
    if (length<0)
    { return body.trim().equals("0")?answer:answer+" "+body;
    }
    byte[] bytes=body.getBytes(StandardCharsets.ISO_8859_1);
    int told
      =Integer.parseInt
        (head.substring(length+LENGTH.length()).split("\\s")[0]);
    return answer+" "
      +new String
        (bytes,0,Math.min(told,bytes.length),StandardCharsets.UTF_8);
  }
}
