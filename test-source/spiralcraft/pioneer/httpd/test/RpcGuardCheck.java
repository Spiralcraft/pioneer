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

import spiralcraft.servlet.rpc.Response;

/**
 * <p>For RpcGuardTest: what the guards of its handlers call
 * </p>
 */
public class RpcGuardCheck
{
  private static volatile int failures;
  private static volatile int runs;

  public static Boolean broken()
  { throw new IllegalStateException("Thrown for the test");
  }

  public static Response denial()
  { return new Response(403,"denied");
  }

  public static Response noDenial()
  { return null;
  }

  public static Response brokenDenial()
  { throw new IllegalStateException("Thrown for the test");
  }

  /**
   * <p>For onFailure
   * </p>
   */
  public static int failed()
  { return ++failures;
  }

  /**
   * <p>What the handlers do
   * </p>
   */
  public static String run()
  {
    runs++;
    return "ran";
  }

  /**
   * @return the status and the text of the answer to a call; and whether
   *   the handler and onFailure were run
   */
  public static String call(String name)
    throws Exception
  {
    int runsBefore=runs;
    int failuresBefore=failures;
    String path="/rpc-guard/"+name;
    String status
      =RawClient.head(false,47180,"GET","ui.test",path).substring(9,12);
    boolean run=runs>runsBefore;
    boolean failed=failures>failuresBefore;
    return status+" "+RawClient.body(47180,"GET","ui.test",path).trim()
      +(run?", handler run":"")
      +(failed?", onFailure run":"");
  }
}
