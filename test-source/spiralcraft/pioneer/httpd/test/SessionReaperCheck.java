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

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import spiralcraft.pioneer.httpd.SimpleHttpSessionManager;

/**
 * <p>A pass of the session reaper over sessions that go away while it runs,
 *   for ReviewFixesTest.assy.xml.
 * </p>
 */
public class SessionReaperCheck
{
  /**
   * <p>Runs one pass over two expired sessions, each of which takes the other
   *   with it when it is invalidated, so whichever comes second is gone when
   *   the pass gets to it.
   * </p>
   *
   * @return "ok", or what went wrong
   */
  public static String pass()
    throws Exception
  {
    SimpleHttpSessionManager manager=new SimpleHttpSessionManager();
    PairedSession first=new PairedSession(manager);
    PairedSession second=new PairedSession(manager);
    first.other=second;
    second.other=first;
    first.setMaxInactiveInterval(-1);
    second.setMaxInactiveInterval(-1);

    // The reaper is private, and otherwise runs by the clock
    Field field=SimpleHttpSessionManager.class.getDeclaredField("_reaper");
    field.setAccessible(true);
    Object reaper=field.get(manager);
    Method reap=reaper.getClass().getDeclaredMethod("reap");
    reap.setAccessible(true);
    try
    { reap.invoke(reaper);
    }
    catch (InvocationTargetException x)
    { return x.getCause().toString();
    }
    return manager.getIds().hasMoreElements()?"sessions left":"ok";
  }

  private static class PairedSession
    extends SimpleHttpSessionManager.Session
  {
    PairedSession other;

    PairedSession(SimpleHttpSessionManager manager)
    { manager.super();
    }

    @Override
    public void invalidate()
    {
      super.invalidate();
      PairedSession next=other;
      other=null;
      if (next!=null)
      { next.invalidate();
      }
    }
  }
}
